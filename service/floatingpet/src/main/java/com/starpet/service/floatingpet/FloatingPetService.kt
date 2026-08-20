package com.starpet.service.floatingpet

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.SystemClock
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import androidx.core.content.ContextCompat
import com.starpet.core.database.AppDatabaseProvider
import com.starpet.core.database.CustomPhraseRepository
import com.starpet.core.database.PetRepository
import com.starpet.core.database.SettingsRepository
import com.starpet.core.model.AnimationType
import com.starpet.core.model.GrowthManager
import com.starpet.core.model.InteractionType
import com.starpet.core.model.LanguageEvent
import com.starpet.core.model.Pet
import com.starpet.core.model.PetInteractionManager
import com.starpet.core.utils.ForegroundDetector
import com.starpet.core.utils.LanguageManager
import com.starpet.core.utils.ServiceBridge
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.random.Random

/**
 * 悬浮桌宠前台服务（FloatingPetService）。
 *
 * 职责：
 * 1. 创建并管理悬浮窗（WindowManager + TYPE_APPLICATION_OVERLAY）
 * 2. 驱动宠物视图：精灵动画、拖拽、点击/长按互动
 * 3. 语言气泡：事件 + 性格加权台词，3 秒自动消失
 * 4. 陪伴养成结算：每分钟 +2 经验 +1 亲密度
 * 5. 自动隐藏：空闲一段时间后淡出并靠边停靠；点击唤醒
 *
 * 生命周期完整：onCreate 初始化 → onStartCommand 显示 → onDestroy 清理回收，
 * 杜绝内存泄漏（协程/回调/动画帧全部随销毁取消，位图统一回收）。
 */
class FloatingPetService : Service() {

    companion object {
        private const val CHANNEL_ID = "starpet_float_channel"
        private const val NOTIFICATION_ID = 1001

        /** 灵动活动触发间隔 */
        private const val ACTIVITY_BURST_INTERVAL_MS = 35_000L

        /** 启动悬浮服务 */
        fun start(context: Context) {
            ContextCompat.startForegroundService(
                context,
                Intent(context, FloatingPetService::class.java),
            )
        }

        /** 停止悬浮服务 */
        fun stop(context: Context) {
            context.stopService(Intent(context, FloatingPetService::class.java))
        }
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val mainHandler = Handler(Looper.getMainLooper())

    private lateinit var floatManager: FloatWindowManager
    private lateinit var settingsRepository: SettingsRepository
    private lateinit var petRepository: PetRepository
    private lateinit var languageManager: LanguageManager

    private var container: FrameLayout? = null
    private var petView: PetFloatingView? = null
    private var bubbleView: SpeechBubbleView? = null
    private var windowParams: android.view.WindowManager.LayoutParams? = null

    /** 当前宠物快照（供互动结算使用） */
    private var currentPet: Pet? = null

    /** 是否已做过离线衰减（仅首次加载时） */
    private var decayApplied = false

    private var idleJob: Job? = null
    private var companyJob: Job? = null

    /** 是否处于边缘停靠（自动隐藏）状态 */
    private var docked = false

    /** 停靠前（正常态）的窗口位置，唤醒时恢复 */
    private var normalX = 0
    private var normalY = 0

    // ------------------------------------------------------------------
    // 生命周期
    // ------------------------------------------------------------------

    override fun onCreate() {
        super.onCreate()
        floatManager = FloatWindowManager(this)
        settingsRepository = SettingsRepository(this)
        val database = AppDatabaseProvider.get(this)
        petRepository = PetRepository(database.petDao())
        // 语言库 = 内置 + 用户自定义台词（离线本地）
        languageManager = LanguageManager(this, CustomPhraseRepository(database.customPhraseDao()))
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // 无悬浮窗权限或总开关关闭 → 立即停止
        if (!floatManager.canDrawOverlays()) {
            stopSelf()
            return START_NOT_STICKY
        }
        startForegroundCompat()
        ServiceBridge.isFloatRunning.value = true

        // 首次启动显示悬浮窗
        if (container == null) {
            showOverlay()
            observePetAndDecay()
            observeAppForeground()
            startCompanyTicker()
            startActivityBurst()
            startAutoHideTimer()
        }
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        // 完整清理：协程、定时器、回调、位图、窗口
        idleJob?.cancel()
        companyJob?.cancel()
        mainHandler.removeCallbacksAndMessages(null)
        petView?.release()
        container?.let { floatManager.removeView(it) }
        container = null
        petView = null
        bubbleView = null
        windowParams = null
        ServiceBridge.isFloatRunning.value = false
        ServiceBridge.overlayVisible.value = false
        scope.cancel()
        super.onDestroy()
    }

    // ------------------------------------------------------------------
    // 悬浮窗
    // ------------------------------------------------------------------

    private fun showOverlay() {
        // 桌宠更小：紧凑窗口（像素角色本身足够小，视觉更精致）
        val w = floatManager.dp(200f)
        val h = floatManager.dp(250f)
        val params = floatManager.createParams(w, h)

        val frame = FrameLayout(this)
        val bubble = SpeechBubbleView(this)
        val pet = PetFloatingView(this, petListener)

        frame.addView(
            bubble,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.TOP or Gravity.CENTER_HORIZONTAL,
            ),
        )
        frame.addView(
            pet,
            FrameLayout.LayoutParams(
                floatManager.dp(165f),
                floatManager.dp(190f),
                Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL,
            ),
        )

        scope.launch {
            // 恢复上次位置；停靠态则从"正常位置"重新停靠，保证唤醒可还原
            val savedX = settingsRepository.currentFloatX()
            val savedY = settingsRepository.currentFloatY()
            val wasDocked = settingsRepository.currentFloatDocked()
            params.x = if (savedX >= 0 && !wasDocked) savedX else (floatManager.screenWidth() - w) / 2
            params.y = if (savedY >= 0 && !wasDocked) savedY else (floatManager.screenHeight() * 0.28f).toInt()
            normalX = params.x
            normalY = params.y

            floatManager.addView(frame, params)
            container = frame
            bubbleView = bubble
            petView = pet
            windowParams = params

            // 语言气泡开关
            scope.launch {
                settingsRepository.bubbleEnabled.collectLatest { enabled -> bubble.bubbleEnabled = enabled }
            }

            if (wasDocked) {
                // 上次退出时处于停靠态 → 保持停靠（窗口移到边缘）
                docked = true
                pet.alpha = 0.35f
                dockNow()
                ServiceBridge.overlayVisible.value = false
            } else {
                ServiceBridge.overlayVisible.value = true
            }
            resetAutoHideTimer()
        }
    }

    private val petListener = object : PetFloatingView.Listener {
        override fun onTap(type: InteractionType) = handleTap(type)

        override fun onDoubleTap() {
            resetAutoHideTimer()
            launchMainApp()
        }

        override fun onLongPress() = handleTap(InteractionType.LONG_PRESS)

        override fun onDrag(deltaX: Int, deltaY: Int) {
            val params = windowParams ?: return
            params.x += deltaX
            params.y += deltaY
            // 限制在屏幕内
            params.x = params.x.coerceIn(-floatManager.dp(60f), floatManager.screenWidth() - params.width + floatManager.dp(60f))
            params.y = params.y.coerceIn(0, floatManager.screenHeight() - floatManager.dp(40f))
            floatManager.updateView(container, params)
            normalX = params.x
            normalY = params.y
            if (docked) undock()
            resetAutoHideTimer()
        }
    }

    // ------------------------------------------------------------------
    // 互动
    // ------------------------------------------------------------------

    private fun handleTap(type: InteractionType) {
        resetAutoHideTimer()
        val pet = currentPet ?: return

        // 停靠状态下首次点击 = 唤醒（不消耗互动）
        if (docked) {
            undock()
            showBubble(languageManager.pick(LanguageEvent.GREETING, pet.personality, pet.level))
            return
        }

        scope.launch {
            val beforeLevel = pet.level
            val outcome = PetInteractionManager.handle(pet, type)
            currentPet = outcome.pet
            petRepository.save(outcome.pet)

            // 播放对应动画
            petView?.playAnimation(outcome.animation)

            // 性格加权台词
            showBubble(languageManager.pick(outcome.event, outcome.pet.personality, outcome.pet.level))

            // 升级提示
            if (outcome.pet.level > beforeLevel) {
                mainHandler.postDelayed({
                    showBubble(languageManager.pick(LanguageEvent.LEVEL_UP, outcome.pet.personality, outcome.pet.level))
                }, 1800L)
            }
        }
    }

    private fun showBubble(message: String) {
        bubbleView?.show(message)
    }

    /** 双击桌宠 → 打开应用主界面（应用与桌宠互相唤醒） */
    private fun launchMainApp() {
        val intent = packageManager.getLaunchIntentForPackage(packageName) ?: return
        intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK or android.content.Intent.FLAG_ACTIVITY_SINGLE_TOP)
        runCatching { startActivity(intent) }
    }

    // ------------------------------------------------------------------
    // 显示策略：应用内 + 桌面主屏幕显示，其他应用打开时隐藏
    // ------------------------------------------------------------------

    /**
     * 根据前台状态控制悬浮窗：
     * - StarPet 页面在前台 → 立即显示；
     * - 退到后台且开启"桌面显示" → 轮询前台应用：
     *   - 是桌面主屏幕（没有其他应用打开）→ 显示（桌面陪伴）；
     *   - 是其他应用 → 隐藏（不遮挡、不影响其他应用使用）；
     * - 未开启桌面显示 / 未授予"使用情况访问"权限 → 仅应用内显示（旧行为）。
     * 容器本身不 removeView，避免频繁重建动画资源。
     */
    private fun observeAppForeground() {
        scope.launch {
            combine(
                ServiceBridge.appForeground,
                settingsRepository.desktopShowEnabled,
            ) { foreground, desktopShow -> foreground to desktopShow }
                .flatMapLatest { (foreground, desktopShow) ->
                    if (foreground) {
                        flowOf(true)
                    } else if (desktopShow && ForegroundDetector.hasUsageAccess(this@FloatingPetService)) {
                        flow {
                            while (isActive) {
                                emit(ForegroundDetector.isDesktopNow(this@FloatingPetService))
                                delay(1_000L)
                            }
                        }.distinctUntilChanged()
                    } else {
                        flowOf(false)
                    }
                }
                .collectLatest { show ->
                    val frame = container ?: return@collectLatest
                    if (show) {
                        if (frame.visibility != View.VISIBLE) frame.visibility = View.VISIBLE
                        petView?.rendering = true
                        if (!docked) ServiceBridge.overlayVisible.value = true
                    } else {
                        if (frame.visibility != View.GONE) frame.visibility = View.GONE
                        petView?.rendering = false
                        ServiceBridge.overlayVisible.value = false
                    }
                }
        }
    }

    // ------------------------------------------------------------------
    // 陪伴养成
    // ------------------------------------------------------------------

    private fun observePetAndDecay() {
        scope.launch {
            petRepository.pet.collectLatest { pet ->
                currentPet = pet
                // 角色/形态/自定义头像变化时，悬浮动画自动切换
                pet?.let {
                    val customAvatar = it.avatar.startsWith("file:") && it.avatar.contains("custom_avatars")
                    petView?.setCustomAvatar(if (customAvatar) it.avatar else null)
                    if (!customAvatar) {
                        petView?.character = it.character
                        petView?.formDir = com.starpet.core.utils.CharacterCatalog.formDir(it.form)
                    }
                }
                if (pet != null && !decayApplied) {
                    decayApplied = true
                    val decayed = GrowthManager.applyTimeDecay(pet)
                    if (decayed != pet) {
                        currentPet = decayed
                        petRepository.save(decayed)
                    }
                }
            }
        }
    }

    /** 每分钟陪伴结算：+2 经验、+1 亲密度（仅悬浮可见时） */
    private fun startCompanyTicker() {
        companyJob?.cancel()
        companyJob = scope.launch {
            while (isActive) {
                delay(60_000)
                if (!ServiceBridge.overlayVisible.value) continue
                val pet = currentPet ?: continue
                val updated = GrowthManager.companionshipTick(pet, 1)
                currentPet = updated
                petRepository.save(updated)
                // 偶发日常闲聊
                if (Random.nextFloat() < 0.25f) {
                    showBubble(languageManager.pick(LanguageEvent.IDLE, updated.personality, updated.level))
                }
            }
        }
    }

    /** 灵动活动：每隔一段时间展示一次"其它形态"的动作，再回到所选形态 */
    private fun startActivityBurst() {
        scope.launch {
            while (isActive) {
                delay(ACTIVITY_BURST_INTERVAL_MS + Random.nextLong(0, 15_000))
                if (!ServiceBridge.overlayVisible.value) continue
                if (docked) continue
                val pet = currentPet ?: continue
                val forms = com.starpet.core.utils.CharacterCatalog.forms(pet.character)
                val currentDir = com.starpet.core.utils.CharacterCatalog.formDir(pet.form)
                // 从其它形态中随机挑一个展示
                val others = forms.filter { com.starpet.core.utils.CharacterCatalog.formDir(it.id) != currentDir }
                if (others.isEmpty()) continue
                val target = others[Random.nextInt(others.size)]
                petView?.playTemporaryActivity(com.starpet.core.utils.CharacterCatalog.formDir(target.id))
            }
        }
    }

    // ------------------------------------------------------------------
    // 自动隐藏（空闲停靠）
    // ------------------------------------------------------------------

    private fun startAutoHideTimer() {
        idleJob?.cancel()
        idleJob = scope.launch {
            settingsRepository.autoHideSeconds.collectLatest { seconds ->
                if (seconds <= 0) return@collectLatest
                delay(seconds * 1000L)
                if (!docked) dock()
            }
        }
    }

    private fun resetAutoHideTimer() {
        // 每次互动后重新计时
        startAutoHideTimer()
    }

    /** 淡出并靠到最近屏幕边缘 */
    private fun dock() {
        if (docked) return
        docked = true
        dockNow()
        petView?.animate()?.alpha(0.35f)?.setDuration(450)?.start()
        ServiceBridge.overlayVisible.value = false
        scope.launch {
            settingsRepository.setFloatDocked(true)
            settingsRepository.setFloatPosition(windowParams?.x ?: normalX, windowParams?.y ?: normalY)
        }
    }

    /** 将窗口移到离正常位置最近的屏幕边缘（停靠） */
    private fun dockNow() {
        val params = windowParams ?: return
        val w = params.width
        val screenW = floatManager.screenWidth()
        params.x = if (normalX + w / 2 < screenW / 2) {
            -floatManager.dp(30f)
        } else {
            screenW - w + floatManager.dp(30f)
        }
        floatManager.updateView(container, params)
    }

    /** 唤醒：恢复透明度与停靠前的位置 */
    private fun undock() {
        if (!docked) return
        val params = windowParams
        if (params != null) {
            params.x = normalX
            params.y = normalY
            floatManager.updateView(container, params)
        }
        petView?.animate()?.alpha(1f)?.setDuration(300)?.start()
        docked = false
        ServiceBridge.overlayVisible.value = true
        scope.launch { settingsRepository.setFloatDocked(false) }
    }

    // ------------------------------------------------------------------
    // 前台通知
    // ------------------------------------------------------------------

    private fun createNotificationChannel() {
        // 通知渠道仅 Android 8.0+ 存在；更低版本直接构建通知（无渠道）
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(CHANNEL_ID, "悬浮桌宠服务", NotificationManager.IMPORTANCE_LOW).apply {
                description = "星伴悬浮桌宠正在后台陪伴你"
                setShowBadge(false)
                enableLights(false)
                enableVibration(false)
            }
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    private fun startForegroundCompat() {
        val icon = if (applicationInfo.icon != 0) applicationInfo.icon else android.R.drawable.ic_menu_info_details
        val notification = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, CHANNEL_ID)
                .setSmallIcon(icon)
                .setContentTitle("星伴桌宠")
                .setContentText("正在桌面上陪伴你～")
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setCategory(Notification.CATEGORY_SERVICE)
                .setColor(Color.parseColor("#87CEFA"))
                .build()
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
                .setSmallIcon(icon)
                .setContentTitle("星伴桌宠")
                .setContentText("正在桌面上陪伴你～")
                .setOngoing(true)
                .setPriority(Notification.PRIORITY_LOW)
                .build()
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }
}

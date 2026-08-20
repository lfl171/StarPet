package com.starpet.core.database

import android.content.Context
import android.net.Uri
import android.util.Base64
import com.google.gson.Gson
import com.starpet.core.model.Pet
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

/**
 * 备份数据结构：宠物 + 设置 + 自定义台词（+ 可选自定义头像 base64）。
 */
data class BackupPayload(
    val app: String = "StarPet",
    val version: Int = 2,
    val exportedAt: Long = System.currentTimeMillis(),
    val pet: Pet? = null,
    val settings: BackupSettings? = null,
    val avatarBase64: String? = null,
    val customPhrases: List<CustomPhraseEntity>? = null,
)

/**
 * 备份中的设置快照（null 表示未设置，恢复时跳过）。
 */
data class BackupSettings(
    val themeMode: String? = null,
    val floatEnabled: Boolean? = null,
    val autoHideSeconds: Int? = null,
    val bubbleEnabled: Boolean? = null,
    val petScale: Float? = null,
    val floatX: Int? = null,
    val floatY: Int? = null,
    val desktopShowEnabled: Boolean? = null,
)

/**
 * 备份与恢复管理器（Storage Access Framework + JSON）。
 *
 * 全部数据本地化：导出为单个 JSON 文件（含设置与宠物，自定义头像以 base64 内嵌），
 * 用户可通过系统文件选择器保存/读取，不依赖任何云端。
 */
class BackupManager(
    private val context: Context,
    private val petRepository: PetRepository,
    private val settingsRepository: SettingsRepository,
) {

    private val gson = Gson()

    /**
     * 导出备份到指定 Uri。
     */
    suspend fun exportTo(uri: Uri): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val pet = petRepository.getNow()
            val avatarBase64 = pet?.avatar
                ?.takeIf { it.startsWith("file:") }
                ?.removePrefix("file:")
                ?.let { File(it) }
                ?.takeIf { it.exists() }
                ?.readBytes()
                ?.let { Base64.encodeToString(it, Base64.NO_WRAP) }

            val payload = BackupPayload(
                exportedAt = System.currentTimeMillis(),
                pet = pet,
                settings = BackupSettings(
                    themeMode = settingsRepository.currentThemeMode().name,
                    floatEnabled = settingsRepository.currentFloatEnabled(),
                    autoHideSeconds = settingsRepository.currentAutoHideSeconds(),
                    bubbleEnabled = settingsRepository.currentBubbleEnabled(),
                    petScale = settingsRepository.currentPetScale(),
                    floatX = settingsRepository.currentFloatX(),
                    floatY = settingsRepository.currentFloatY(),
                    desktopShowEnabled = settingsRepository.currentDesktopShowEnabled(),
                ),
                avatarBase64 = avatarBase64,
                customPhrases = AppDatabaseProvider.get(context).customPhraseDao().getAll(),
            )
            val json = gson.toJson(payload)
            context.contentResolver.openOutputStream(uri, "w")?.use { out ->
                out.write(json.toByteArray(Charsets.UTF_8))
                out.flush()
            } ?: throw IOException("无法打开输出流：$uri")
        }
    }

    /**
     * 从指定 Uri 恢复备份。
     * 恢复过程直接操作"活"数据库（删除旧数据后写入备份数据），
     * 所有正在观察的 Flow 会由 Room 自动推送更新，无需重启。
     */
    suspend fun importFrom(uri: Uri): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val json = context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                ?: throw IOException("无法打开输入流：$uri")
            val payload = runCatching { gson.fromJson(json, BackupPayload::class.java) }
                .getOrElse { throw IOException("备份文件格式错误") }

            // 1. 恢复自定义头像（如有；保留原目录标识，使悬浮桌宠继续识别自定义头像模式）
            var avatarPath = payload.pet?.avatar.orEmpty()
            if (!payload.avatarBase64.isNullOrEmpty() && avatarPath.startsWith("file:")) {
                val dirName = if (avatarPath.contains("custom_avatars")) "custom_avatars" else "avatars"
                val dir = File(context.filesDir, dirName).apply { mkdirs() }
                val target = File(dir, "restored_${System.currentTimeMillis()}.png")
                target.writeBytes(Base64.decode(payload.avatarBase64, Base64.NO_WRAP))
                avatarPath = "file:${target.absolutePath}"
            }

            // 2. 恢复宠物数据
            payload.pet?.let { restored ->
                val dao = AppDatabaseProvider.get(context).petDao()
                dao.deleteAll()
                dao.insert(PetMapper.toEntity(restored.copy(id = 0L, avatar = avatarPath)))
            }

            // 3. 恢复设置
            payload.settings?.let { s ->
                s.themeMode?.let { raw ->
                    runCatching { settingsRepository.setThemeMode(com.starpet.core.utils.design.ThemeMode.valueOf(raw)) }
                }
                s.floatEnabled?.let { settingsRepository.setFloatEnabled(it) }
                s.autoHideSeconds?.let { settingsRepository.setAutoHideSeconds(it) }
                s.bubbleEnabled?.let { settingsRepository.setBubbleEnabled(it) }
                s.petScale?.let { settingsRepository.setPetScale(it) }
                s.floatX?.takeIf { it >= 0 }?.let { x -> s.floatY?.takeIf { y -> y >= 0 }?.let { y -> settingsRepository.setFloatPosition(x, y) } }
                s.desktopShowEnabled?.let { settingsRepository.setDesktopShowEnabled(it) }
            }

            // 4. 恢复自定义台词
            val phraseDao = AppDatabaseProvider.get(context).customPhraseDao()
            payload.customPhrases?.let { phrases ->
                phraseDao.clear()
                phrases.forEach { phraseDao.insert(it.copy(id = 0L)) }
            }
            // 恢复完成（固定返回类型为 Unit）
            Unit
        }
    }
}

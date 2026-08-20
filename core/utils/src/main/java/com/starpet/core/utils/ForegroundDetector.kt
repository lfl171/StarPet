package com.starpet.core.utils

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Process

/**
 * 前台应用检测器（仅本地，无网络）：判断当前前台是否为"桌面主屏幕"。
 *
 * 用于"桌宠在应用内 + 桌面主屏幕显示，其他应用打开时隐藏"的显示策略：
 * - 需要"使用情况访问"权限（PACKAGE_USAGE_STATS，用户在系统设置手动授予）；
 * - 未授权时降级为"仅应用内显示"（与旧行为一致）。
 *
 * 注意：以"包名/类名"（组件）识别桌面，避免同一包名下的普通界面
 * （如系统设置的 Settings 主界面）被误判为桌面（FallbackHome 同属 settings 包）。
 */
object ForegroundDetector {

    /** 是否已授予"使用情况访问"权限 */
    fun hasUsageAccess(context: Context): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName,
            )
        } else {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName,
            )
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    /** 桌面（Launcher）组件集合，格式 "包名/类名" */
    fun launcherComponents(context: Context): Set<String> {
        val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val fromQuery = runCatching {
            context.packageManager
                .queryIntentActivities(home, PackageManager.MATCH_ALL)
                .mapNotNull { it.activityInfo?.component() }
        }.getOrDefault(emptyList())
        // 兜底：默认 Launcher（resolveActivity 不受可见性过滤影响）
        val default = runCatching {
            context.packageManager
                .resolveActivity(home, PackageManager.MATCH_DEFAULT_ONLY)
                ?.activityInfo
                ?.component()
        }.getOrNull()
        return (fromQuery + listOfNotNull(default)).toSet()
    }

    /** 当前前台（顶部）组件，格式 "包名/类名"；无权限或查询失败返回 null */
    fun currentTopComponent(context: Context): String? {
        if (!hasUsageAccess(context)) return null
        return runCatching {
            val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
            val end = System.currentTimeMillis()
            val events = usm.queryEvents(end - 10_000L, end)
            var top: String? = null
            var lastTs = 0L
            val event = UsageEvents.Event()
            while (events.hasNextEvent()) {
                events.getNextEvent(event)
                val resumed = event.eventType == UsageEvents.Event.ACTIVITY_RESUMED ||
                    event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND
                if (resumed && event.timeStamp >= lastTs) {
                    lastTs = event.timeStamp
                    top = "${event.packageName}/${event.className}"
                }
            }
            top
        }.getOrNull()
    }

    /** 当前前台是否为桌面主屏幕 */
    fun isDesktopNow(context: Context): Boolean {
        val top = currentTopComponent(context) ?: return false
        return top in launcherComponents(context)
    }

    /** ActivityInfo → "包名/类名"（className 若为相对名则补全） */
    private fun android.content.pm.ActivityInfo.component(): String {
        val cls = if (name.startsWith(".")) packageName + name else name
        return "$packageName/$cls"
    }
}

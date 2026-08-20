package com.starpet.core.database

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.starpet.core.utils.design.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/** DataStore 委托（进程内单例） */
private val Context.settingsDataStore by preferencesDataStore(name = "starpet_settings")

/**
 * 设置仓库：主题 / 悬浮开关 / 自动隐藏 / 语言气泡 / 悬浮位置等，
 * 全部持久化在本地 DataStore（Preferences）中。
 */
class SettingsRepository(private val context: Context) {

    private object Keys {
        val THEME = stringPreferencesKey("theme_mode")
        val FLOAT_ENABLED = booleanPreferencesKey("float_enabled")
        val AUTO_HIDE_SECONDS = intPreferencesKey("auto_hide_seconds")
        val BUBBLE_ENABLED = booleanPreferencesKey("bubble_enabled")
        val PET_SCALE = floatPreferencesKey("pet_scale")
        val FLOAT_X = intPreferencesKey("float_x")
        val FLOAT_Y = intPreferencesKey("float_y")
        val FLOAT_DOCKED = booleanPreferencesKey("float_docked")
        val DESKTOP_SHOW = booleanPreferencesKey("desktop_show_enabled")
    }

    // ---------- 读取（Flow） ----------

    /** 主题模式 */
    val themeMode: Flow<ThemeMode> = context.settingsDataStore.data.map { prefs ->
        prefs[Keys.THEME]?.let { raw ->
            runCatching { ThemeMode.valueOf(raw) }.getOrDefault(ThemeMode.DEEP_SPACE)
        } ?: ThemeMode.DEEP_SPACE
    }

    /** 悬浮桌宠总开关 */
    val floatEnabled: Flow<Boolean> = context.settingsDataStore.data.map { it[Keys.FLOAT_ENABLED] ?: true }

    /** 自动隐藏等待秒数（0 表示不自动隐藏） */
    val autoHideSeconds: Flow<Int> = context.settingsDataStore.data.map { it[Keys.AUTO_HIDE_SECONDS] ?: 60 }

    /** 语言气泡开关 */
    val bubbleEnabled: Flow<Boolean> = context.settingsDataStore.data.map { it[Keys.BUBBLE_ENABLED] ?: true }

    /** 悬浮宠物缩放 */
    val petScale: Flow<Float> = context.settingsDataStore.data.map { it[Keys.PET_SCALE] ?: 1f }

    /** 悬浮位置 X（-1 = 未记录，居中） */
    val floatX: Flow<Int> = context.settingsDataStore.data.map { it[Keys.FLOAT_X] ?: -1 }

    /** 悬浮位置 Y（-1 = 未记录，居中） */
    val floatY: Flow<Int> = context.settingsDataStore.data.map { it[Keys.FLOAT_Y] ?: -1 }

    /** 是否处于边缘停靠（自动隐藏）状态 */
    val floatDocked: Flow<Boolean> = context.settingsDataStore.data.map { it[Keys.FLOAT_DOCKED] ?: false }

    /** 是否在桌面主屏幕也显示桌宠（需要"使用情况访问"权限） */
    val desktopShowEnabled: Flow<Boolean> = context.settingsDataStore.data.map { it[Keys.DESKTOP_SHOW] ?: true }

    // ---------- 写入 ----------

    suspend fun setThemeMode(mode: ThemeMode) {
        context.settingsDataStore.edit { it[Keys.THEME] = mode.name }
    }

    suspend fun setFloatEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.FLOAT_ENABLED] = enabled }
    }

    suspend fun setAutoHideSeconds(seconds: Int) {
        context.settingsDataStore.edit { it[Keys.AUTO_HIDE_SECONDS] = seconds.coerceIn(0, 600) }
    }

    suspend fun setBubbleEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.BUBBLE_ENABLED] = enabled }
    }

    suspend fun setPetScale(scale: Float) {
        context.settingsDataStore.edit { it[Keys.PET_SCALE] = scale.coerceIn(0.5f, 2f) }
    }

    suspend fun setFloatPosition(x: Int, y: Int) {
        context.settingsDataStore.edit {
            it[Keys.FLOAT_X] = x
            it[Keys.FLOAT_Y] = y
        }
    }

    suspend fun setFloatDocked(docked: Boolean) {
        context.settingsDataStore.edit { it[Keys.FLOAT_DOCKED] = docked }
    }

    suspend fun setDesktopShowEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.DESKTOP_SHOW] = enabled }
    }

    // ---------- 一次性读取（备份等场景） ----------

    suspend fun currentThemeMode(): ThemeMode = themeMode.first()
    suspend fun currentFloatEnabled(): Boolean = floatEnabled.first()
    suspend fun currentAutoHideSeconds(): Int = autoHideSeconds.first()
    suspend fun currentBubbleEnabled(): Boolean = bubbleEnabled.first()
    suspend fun currentPetScale(): Float = petScale.first()
    suspend fun currentFloatX(): Int = floatX.first()
    suspend fun currentFloatY(): Int = floatY.first()
    suspend fun currentFloatDocked(): Boolean = floatDocked.first()
    suspend fun currentDesktopShowEnabled(): Boolean = desktopShowEnabled.first()
}

package com.starpet.app

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.starpet.core.utils.design.ThemeMode
import com.starpet.core.utils.design.StarPetTheme

/**
 * 主入口 Activity：装配主题（随设置切换）并挂载 [MainScreen]。
 *
 * 遵循"避免大量 Activity 代码"：本类只做主题装配与权限申请，
 * 页面/导航全部下沉到 Compose。
 */
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Android 13+ 前台服务通知权限（不影响功能，仅通知展示）
        if (Build.VERSION.SDK_INT >= 33) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        }

        val container = (application as StarPetApplication).container

        setContent {
            val themeMode by container.settingsRepository.themeMode
                .collectAsStateWithLifecycle(initialValue = ThemeMode.DEEP_SPACE)
            StarPetTheme(mode = themeMode) {
                MainScreen(container)
            }
        }
    }
}

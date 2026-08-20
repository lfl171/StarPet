package com.starpet.app

import android.app.Application
import android.os.Bundle
import com.starpet.core.utils.ServiceBridge

/**
 * StarPet 应用入口：持有全局组合根 [AppContainer]，并跟踪应用前后台状态。
 */
class StarPetApplication : Application() {

    /** 组合根（懒加载单例） */
    val container: AppContainer by lazy { AppContainer(this) }

    /** 前台 Activity 计数（>0 表示应用在前台） */
    private var resumedCount = 0

    override fun onCreate() {
        super.onCreate()
        registerActivityLifecycleCallbacks(object : ActivityLifecycleCallbacks {
            override fun onActivityResumed(activity: android.app.Activity) {
                resumedCount++
                ServiceBridge.appForeground.value = resumedCount > 0
            }

            override fun onActivityPaused(activity: android.app.Activity) {
                resumedCount = (resumedCount - 1).coerceAtLeast(0)
                ServiceBridge.appForeground.value = resumedCount > 0
            }

            override fun onActivityCreated(activity: android.app.Activity, savedInstanceState: Bundle?) = Unit
            override fun onActivityStarted(activity: android.app.Activity) = Unit
            override fun onActivityStopped(activity: android.app.Activity) = Unit
            override fun onActivitySaveInstanceState(activity: android.app.Activity, outState: Bundle) = Unit
            override fun onActivityDestroyed(activity: android.app.Activity) = Unit
        })
    }
}

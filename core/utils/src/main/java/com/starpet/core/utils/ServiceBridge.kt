package com.starpet.core.utils

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * 悬浮服务与应用内共享的桥接状态。
 *
 * 服务层（service:floatingpet）写入，功能层/壳工程只读，
 * 避免 feature 模块反向依赖 service 模块。
 */
object ServiceBridge {

    /** 悬浮服务是否在运行 */
    val isFloatRunning = MutableStateFlow(false)

    /** 悬浮窗当前是否可见（自动隐藏/应用退到后台后为 false） */
    val overlayVisible = MutableStateFlow(false)

    /** 应用是否处于前台（StarPet 页面可见时桌宠才显示，不覆盖其他应用） */
    val appForeground = MutableStateFlow(true)

    /** 陪伴计时器脉冲：每分钟由"当前可见方"发出一次，用于养成结算去重 */
    val companionPulse = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
}

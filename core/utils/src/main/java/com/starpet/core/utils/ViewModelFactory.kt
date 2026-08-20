package com.starpet.core.utils

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider

/**
 * 简易 ViewModel 工厂：避免为每个 ViewModel 手写 Factory 类。
 *
 * 用法：viewModel(factory = vmFactory { HomeViewModel(container.petRepository, ...) })
 */
fun <VM : ViewModel> vmFactory(create: () -> VM): ViewModelProvider.Factory =
    object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = create() as T
    }

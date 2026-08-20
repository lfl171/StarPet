package com.starpet.app

import android.content.Context
import com.starpet.core.database.AppDatabaseProvider
import com.starpet.core.database.BackupManager
import com.starpet.core.database.CustomPhraseRepository
import com.starpet.core.database.PetRepository
import com.starpet.core.database.SettingsRepository
import com.starpet.core.utils.LanguageManager
import com.starpet.feature.customize.CustomizeViewModel
import com.starpet.feature.growth.GrowthViewModel
import com.starpet.feature.home.HomeViewModel
import com.starpet.feature.pet.PetViewModel
import com.starpet.feature.setting.SettingsViewModel

/**
 * 组合根（Composition Root）：手动依赖注入容器。
 *
 * 所有跨模块依赖在此一次性组装，各 Feature 的 ViewModel 由本容器提供，
 * 保持"UI 层不感知依赖来源"，且不引入额外 DI 框架（零第三方依赖）。
 */
class AppContainer(context: Context) {

    private val appContext = context.applicationContext

    // ---------- 单例依赖 ----------

    val database by lazy { AppDatabaseProvider.get(appContext) }
    val petRepository by lazy { PetRepository(database.petDao()) }
    val settingsRepository by lazy { SettingsRepository(appContext) }
    val customPhraseRepository by lazy { CustomPhraseRepository(database.customPhraseDao()) }
    val languageManager by lazy { LanguageManager(appContext, customPhraseRepository) }
    val backupManager by lazy { BackupManager(appContext, petRepository, settingsRepository) }

    // ---------- ViewModel 工厂 ----------

    fun homeViewModel(): HomeViewModel =
        HomeViewModel(petRepository, settingsRepository, languageManager)

    fun petViewModel(): PetViewModel =
        PetViewModel(petRepository)

    fun customizeViewModel(): CustomizeViewModel =
        CustomizeViewModel(petRepository, appContext)

    fun growthViewModel(): GrowthViewModel =
        GrowthViewModel(petRepository)

    fun settingsViewModel(): SettingsViewModel =
        SettingsViewModel(settingsRepository, petRepository, backupManager, customPhraseRepository)
}

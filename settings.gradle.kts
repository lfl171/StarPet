// StarPet 星伴 —— 多模块 Android 离线桌宠养成应用
// 模块划分遵循 Clean Architecture：
//   app（壳工程/组合根） -> feature/*（页面） -> core/*（领域/数据/能力） ，service/*（悬浮桌宠服务）
pluginManagement {
    repositories {
        // 本地插件仓库：提供离线缓存缺失的插件 marker（com.android.library / kotlin.jvm），
        // 其余插件仍从 google/mavenCentral 缓存解析
        maven { url = uri("$rootDir/gradle/plugin-repo") }
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "StarPet"

// ---- 核心层：领域模型（纯 Kotlin JVM） ----
include(":core:model")
// ---- 核心层：数据（Room + DataStore + 备份） ----
include(":core:database")
// ---- 核心层：能力（精灵动画 / 工具与设计系统） ----
include(":core:animation")
include(":core:utils")
// ---- 功能层：五个页面 ----
include(":feature:home")
include(":feature:pet")
include(":feature:customize")
include(":feature:growth")
include(":feature:setting")
// ---- 服务层：悬浮桌宠 ----
include(":service:floatingpet")
// ---- 应用壳 ----
include(":app")

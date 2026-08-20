// StarPet 根构建脚本：仅声明插件版本，各模块按需应用
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.ksp) apply false
}

// ---- 离线依赖版本钉死 ----
// 离线沙箱的 Gradle 缓存只包含以下版本的传递依赖（NightHabit 构建沉淀），
// 统一强制到缓存版本，避免解析到未缓存的传递版本导致离线失败。
// 联网环境可删除本段，改用最新依赖版本。
subprojects {
    configurations.configureEach {
        resolutionStrategy {
            force(
                "androidx.annotation:annotation:1.8.1",
                "androidx.annotation:annotation-experimental:1.4.1",
                "androidx.collection:collection:1.4.4",
                "androidx.concurrent:concurrent-futures:1.1.0",
                "androidx.lifecycle:lifecycle-runtime:2.8.6",
                "androidx.lifecycle:lifecycle-runtime-compose:2.8.6",
                "androidx.lifecycle:lifecycle-common:2.8.6",
                "androidx.lifecycle:lifecycle-viewmodel:2.8.6",
            )
        }
    }
}

// 数据层模块：Room 数据库 + DataStore 设置 + 备份恢复
plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.ksp)
}

android {
    namespace = "com.starpet.core.database"
    compileSdk = 35
    buildToolsVersion = "36.0.0"

    defaultConfig {
        minSdk = 24
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    lint {
        checkReleaseBuilds = false
        abortOnError = false
    }
}

dependencies {
    implementation(project(":core:model"))
    implementation(project(":core:utils"))
    implementation(libs.androidx.core.ktx)
    // Room 数据库类型是本模块公开 API（AppDatabase 等），用 api 暴露给消费方
    api(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.gson)
    // DataStore 1.1.1 传递依赖 okio 3.4.0，离线缓存仅有 3.9.0，显式提升版本
    implementation("com.squareup.okio:okio:3.9.0")
}

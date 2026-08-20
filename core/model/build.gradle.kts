// 领域模型模块：纯 Kotlin JVM，零 Android 依赖，便于单元测试与复用
plugins {
    id("java-library")
    alias(libs.plugins.kotlin.jvm)
}

kotlin {
    jvmToolchain(17)
}

java {
    withSourcesJar()
}

dependencies {
    // 纯 Kotlin，无第三方依赖
}

// ---- 离线单测方案 ----
// 沙箱无网络无法下载 JUnit；这里提供内置断言测试运行器，
// 通过 `./gradlew :core:model:runLogicTests` 执行全部纯逻辑单测。
// 联网环境可取消注释 libs.versions.toml 中的 junit，并迁移到标准 @Test。
tasks.register<JavaExec>("runLogicTests") {
    group = "verification"
    description = "运行无 JUnit 依赖的纯逻辑单元测试（离线断言运行器）"
    classpath = sourceSets["test"].runtimeClasspath
    mainClass.set("com.starpet.core.model.TestRunnerKt")
}

tasks.named("test") {
    enabled = false
    // 说明：无 JUnit 依赖时 test 任务无可运行测试；单测通过 runLogicTests 执行
    doFirst { logger.lifecycle("离线模式：请使用 :core:model:runLogicTests 运行单元测试") }
}

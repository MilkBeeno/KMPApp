import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import org.jetbrains.compose.ExperimentalComposeLibrary

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidLibrary)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.detekt)
}

kotlin {
    explicitApi()
    compilerOptions {
        allWarningsAsErrors.set(providers.environmentVariable("CI").map { it == "true" }.orElse(false))
    }
    androidTarget {
        compilerOptions {
            jvmTarget.set(JvmTarget.fromTarget(libs.versions.jvm.get()))
        }
    }
    @OptIn(ExperimentalWasmDsl::class)
    wasmJs {
        browser {
            testTask {
                useKarma {
                    useChromeHeadless()
                }
            }
        }
    }
    listOf(
        iosArm64(),
        iosSimulatorArm64(),
    ).forEach { target ->
        target.binaries.framework {
            baseName = "Shared"
            isStatic = true
            binaryOption("bundleId", "com.hlc.kmpapp.shared")
        }
    }
    jvmToolchain(libs.versions.jvm.get().toInt())
    sourceSets {
        commonMain.dependencies {
            api(compose.runtime)
            implementation(compose.foundation)
            implementation(compose.material3)
            api(compose.ui)
            implementation(compose.components.resources)
            implementation(libs.compose.materialIconsCore)
            implementation(libs.compose.uiToolingPreview)
        }
        androidMain.dependencies {
            implementation(libs.androidx.activity.compose)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
        }
        wasmJsTest.dependencies {
            // 界面测试只在 Web 上跑：放进 commonTest 会被编进 Android 的 JVM 单测，而那里还没配置 Robolectric
            @OptIn(ExperimentalComposeLibrary::class)
            implementation(compose.uiTest)
        }
    }
}

android {
    namespace = "com.hlc.kmpapp.shared"
    compileSdk = libs.versions.android.compileSdk.get().toInt()
    defaultConfig {
        minSdk = libs.versions.android.minSdk.get().toInt()
    }
    compileOptions {
        sourceCompatibility = JavaVersion.toVersion(libs.versions.jvm.get())
        targetCompatibility = JavaVersion.toVersion(libs.versions.jvm.get())
    }
}

compose.resources {
    packageOfResClass = "com.hlc.kmpapp.resources"
}

detekt {
    source.setFrom(
        "src/commonMain/kotlin",
        "src/androidMain/kotlin",
        "src/iosMain/kotlin",
        "src/wasmJsMain/kotlin",
    )
    config.setFrom(rootProject.file("config/detekt/detekt.yml"))
    // 只运行项目自定义规则（kmp-design），不启用 detekt 默认规则集
    disableDefaultRuleSets = true
}

dependencies {
    debugImplementation(libs.compose.uiTooling)
    // detekt 自带 Kotlin 运行时，不把规则模块的 kotlin-stdlib 带进去
    detektPlugins(project(":detekt-rules")) { isTransitive = false }
}

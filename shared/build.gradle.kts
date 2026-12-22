import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import org.jetbrains.compose.ExperimentalComposeLibrary

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidLibrary)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.kotlinSerialization)
    alias(libs.plugins.detekt)
}

kotlin {
    explicitApi()
    compilerOptions {
        allWarningsAsErrors.set(providers.environmentVariable("CI").map { it == "true" }.orElse(false))
        // 界面测试的基类 UiTestBase 是 expect/actual 类（仍是 Beta 特性）
        freeCompilerArgs.add("-Xexpect-actual-classes")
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
        // runComposeUiTest 在 Web 上返回 JS Promise，测试编译需要 Wasm 互操作的 opt-in
        compilations.named("test") {
            compileTaskProvider.configure {
                compilerOptions.optIn.add("kotlin.js.ExperimentalWasmJsInterop")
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
            implementation(libs.ktor.client.core)
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.lifecycle.viewmodelCompose)
            implementation(libs.lifecycle.runtimeCompose)
            implementation(libs.coil.compose)
            implementation(libs.coil.networkKtor3)
        }
        androidMain.dependencies {
            implementation(libs.androidx.activity.compose)
            implementation(libs.ktor.client.okhttp)
        }
        iosMain.dependencies {
            implementation(libs.ktor.client.darwin)
        }
        wasmJsMain.dependencies {
            implementation(libs.ktor.client.js)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.ktor.client.mock)
            // 界面测试写在 commonTest，三端都跑
            @OptIn(ExperimentalComposeLibrary::class)
            implementation(compose.uiTest)
        }
        androidUnitTest.dependencies {
            // Android 的界面测试用 Robolectric 在 JVM 上跑
            implementation(libs.robolectric)
            implementation(libs.androidx.compose.uiTestJunit4)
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
    // Robolectric 界面测试要读应用资源（字符串等）
    testOptions.unitTests.isIncludeAndroidResources = true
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

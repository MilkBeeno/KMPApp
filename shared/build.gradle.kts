import java.util.Properties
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

/**
 * 把本机配置生成为 Kotlin 常量，输出在 build/ 下，不进仓库。
 *
 * 每一项先读 local.properties，再读环境变量；都没有时生成空字符串，应用照常编译，只是请求会直接失败。
 * 编译产物会带上这些值，并进入本机的 Gradle 构建缓存；所以不要给 CI 配真实值，也不要接远端构建缓存。
 */
abstract class GenerateAppConfig : DefaultTask() {
    @get:Input
    abstract val values: MapProperty<String, String>

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @TaskAction
    fun generate() {
        val baseUrl = values.get().getValue("API_BASE_URL")
        require(baseUrl.isEmpty() || baseUrl.startsWith("https://") || baseUrl.startsWith("http://localhost")) {
            "kmpapp.api.baseUrl 必须以 https:// 开头"
        }
        listOf("USER_AGREEMENT_URL", "PRIVACY_POLICY_URL").forEach { name ->
            val url = values.get().getValue(name)
            require(url.isEmpty() || url.startsWith("https://")) { "$name 必须以 https:// 开头" }
        }
        // 这两页在应用里打开，本机调试时可以指向 localhost
        listOf("CAPTCHA_URL", "DELETE_ACCOUNT_URL").forEach { name ->
            val url = values.get().getValue(name)
            require(url.isEmpty() || url.startsWith("https://") || Regex("^http://localhost(:\\d+)?(/.*)?$").matches(url)) {
                "$name 必须以 https:// 开头（本机调试可以用 http://localhost）"
            }
        }
        // 开发工具里可切换的域名：名称=地址|环境标记;名称=地址
        values.get().getValue("API_HOSTS").split(';').filter { it.isNotBlank() }.forEach { entry ->
            val name = entry.substringBefore('=', "").trim()
            val address = entry.substringAfter('=', "").substringBefore('|').trim()
            // 与应用里 DevTools.normalizeAddress 同一条规则，免得这里放过的项到了应用里被悄悄丢掉
            val allowed = Regex("""(https://[^/:@?#\\\s]+|http://localhost)(:\d+)?(/[^@?#\\\s]*)?""")
            require(name.isNotEmpty() && allowed.matches(address)) {
                "kmpapp.api.hosts 的每一项应为「名称=https://地址」，可加「|环境标记」，多项用 ; 分隔"
            }
        }
        listOf("PASSWORD_KEY", "PASSWORD_IV", "CODE_REQUEST_KEY").forEach { name ->
            val size = values.get().getValue(name).toByteArray().size
            require(size == 0 || size == 8) { "$name 必须是 8 字节，见 README 的「接口配置」" }
        }
        val constants = values.get().toSortedMap().entries.joinToString("\n") { (name, value) ->
            val escaped = value.replace("\\", "\\\\").replace("\"", "\\\"").replace("$", "\\$")
            "    const val $name: String = \"$escaped\""
        }
        outputDir.file("com/hlc/kmpapp/core/config/GeneratedAppConfig.kt").get().asFile.apply {
            parentFile.mkdirs()
            writeText("package com.hlc.kmpapp.core.config\n\ninternal object GeneratedAppConfig {\n$constants\n}\n")
        }
    }
}

val localProperties = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) file.inputStream().use(::load)
}

fun localConfig(property: String, environment: String): String =
    localProperties.getProperty(property) ?: providers.environmentVariable(environment).orNull.orEmpty()

val generateAppConfig = tasks.register<GenerateAppConfig>("generateAppConfig") {
    values.putAll(
        mapOf(
            "APP_VERSION" to libs.versions.app.version.get(),
            "API_BASE_URL" to localConfig("kmpapp.api.baseUrl", "KMPAPP_API_BASE_URL"),
            "API_ENVIRONMENT" to localConfig("kmpapp.api.environment", "KMPAPP_API_ENVIRONMENT"),
            "PASSWORD_KEY" to localConfig("kmpapp.password.key", "KMPAPP_PASSWORD_KEY"),
            "PASSWORD_IV" to localConfig("kmpapp.password.iv", "KMPAPP_PASSWORD_IV"),
            "CODE_REQUEST_KEY" to localConfig("kmpapp.code.key", "KMPAPP_CODE_KEY"),
            "USER_AGREEMENT_URL" to localConfig("kmpapp.url.userAgreement", "KMPAPP_URL_USER_AGREEMENT"),
            "PRIVACY_POLICY_URL" to localConfig("kmpapp.url.privacyPolicy", "KMPAPP_URL_PRIVACY_POLICY"),
            "DEV_TOOLS" to localConfig("kmpapp.devtools", "KMPAPP_DEVTOOLS"),
            "API_HOSTS" to localConfig("kmpapp.api.hosts", "KMPAPP_API_HOSTS"),
            "CAPTCHA_URL" to localConfig("kmpapp.url.captcha", "KMPAPP_URL_CAPTCHA"),
            "DELETE_ACCOUNT_URL" to localConfig("kmpapp.url.deleteAccount", "KMPAPP_URL_DELETE_ACCOUNT"),
        ),
    )
    outputDir.set(layout.buildDirectory.dir("generated/appConfig/kotlin"))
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
        commonMain {
            kotlin.srcDir(generateAppConfig)
        }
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
            // iOS 的边缘右滑返回
            implementation(libs.compose.uiBackhandler)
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

// 契约校验与参考文档使用现有 Android/JVM 测试基础设施，无需私有包源或 TS 工具链。
val contractReference = layout.buildDirectory.file("reports/contract/reference.md")
tasks.withType<Test>().configureEach {
    if (name == "testDebugUnitTest") {
        systemProperty("kmpapp.contractReference", contractReference.get().asFile.absolutePath)
        systemProperty("kmpapp.repositoryRoot", rootProject.projectDir.absolutePath)
        outputs.file(contractReference)
    }
}
tasks.register("contractTest") {
    group = "verification"
    description = "Validate shared Kotlin API contracts and generate build/reports/contract/reference.md."
    dependsOn("testDebugUnitTest")
}

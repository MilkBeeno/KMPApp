plugins {
    alias(libs.plugins.kotlinAndroid) apply false
    alias(libs.plugins.kotlinMultiplatform) apply false
    alias(libs.plugins.kotlinJvm) apply false
    alias(libs.plugins.androidApplication) apply false
    alias(libs.plugins.androidLibrary) apply false
    alias(libs.plugins.composeMultiplatform) apply false
    alias(libs.plugins.composeCompiler) apply false
    alias(libs.plugins.kotlinSerialization) apply false
    alias(libs.plugins.detekt) apply false
}

// 把仓库自带的 git 钩子（.githooks/）设为本仓库的钩子目录，每个克隆执行一次。
tasks.register<Exec>("installGitHooks") {
    group = "verification"
    description = "Use .githooks/ as this clone's git hooks directory."
    commandLine("git", "config", "core.hooksPath", ".githooks")
}

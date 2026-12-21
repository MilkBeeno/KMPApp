pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
    }
}
rootProject.name = "KMPApp"
enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")
include(":shared", ":androidApp", ":desktopApp", ":detekt-rules")

pluginManagement {
    includeBuild("build-logic")
    repositories {
        maven("https://maven.fabricmc.net/")
        gradlePluginPortal()
    }
}

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

rootProject.name = "marquetry"

include("core", "script", "raster", "preview", "fabric", "showcase", "commentcheck")
project(":commentcheck").projectDir = file("tools/commentcheck")

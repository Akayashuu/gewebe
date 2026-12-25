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

rootProject.name = "gewebe"

include("core", "script", "raster", "preview", "fabric", "fabric-26", "showcase", "showcase-26", "commentcheck")
project(":commentcheck").projectDir = file("tools/commentcheck")

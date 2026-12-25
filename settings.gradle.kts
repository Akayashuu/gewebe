pluginManagement {
    includeBuild("build-logic")
    repositories {
        maven("https://maven.fabricmc.net/")
        gradlePluginPortal()
    }
}

rootProject.name = "vitrail"

include("core", "raster", "fabric", "showcase", "commentcheck")
project(":commentcheck").projectDir = file("tools/commentcheck")

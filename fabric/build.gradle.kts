plugins {
    id("vitrail.java")
    `java-library`
    alias(libs.plugins.fabric.loom)
}

base {
    archivesName = "vitrail"
}

dependencies {
    compileOnly(libs.errorprone.annotations)
    minecraft(libs.minecraft)
    mappings(variantOf(libs.yarn) { classifier("v2") })
    modImplementation(libs.fabric.loader)
    api(project(":core"))
    include(project(":core"))
}

tasks.processResources {
    val version = project.version.toString()
    inputs.property("version", version)
    filesMatching("fabric.mod.json") {
        expand("version" to version)
    }
}

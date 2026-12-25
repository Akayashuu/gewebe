plugins {
    id("vitrail.java")
    alias(libs.plugins.fabric.loom)
}

base {
    archivesName = "vitrail-showcase"
}

dependencies {
    compileOnly(libs.errorprone.annotations)
    minecraft(libs.minecraft)
    mappings(variantOf(libs.yarn) { classifier("v2") })
    modImplementation(libs.fabric.loader)
    modImplementation(libs.fabric.api)
    implementation(project(path = ":fabric", configuration = "namedElements"))
    implementation(project(":core"))
}

plugins {
    id("marquetry.java")
    alias(libs.plugins.fabric.loom)
}

base {
    archivesName = "marquetry-showcase"
}

loom {
    splitEnvironmentSourceSets()
    mods {
        register("marquetry-showcase") {
            sourceSet(sourceSets.main.get())
            sourceSet(sourceSets["client"])
        }
    }
}

sourceSets.test {
    compileClasspath += sourceSets["client"].output + sourceSets["client"].compileClasspath
    runtimeClasspath += sourceSets["client"].output + sourceSets["client"].runtimeClasspath
}

dependencies {
    minecraft(libs.minecraft)
    mappings(variantOf(libs.yarn) { classifier("v2") })
    modImplementation(libs.fabric.loader)
    modImplementation(libs.fabric.api)
    compileOnly(libs.errorprone.annotations)
    "clientCompileOnly"(libs.jspecify)
    "clientImplementation"(project(path = ":fabric", configuration = "namedElements"))
    "clientImplementation"(project(":core"))
    "clientImplementation"(project(":script"))
}

tasks.processResources {
    val version = project.version.toString()
    inputs.property("version", version)
    filesMatching("fabric.mod.json") {
        expand("version" to version)
    }
}

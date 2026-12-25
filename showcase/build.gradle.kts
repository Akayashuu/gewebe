plugins {
    id("gewebe.java")
    id("net.fabricmc.fabric-loom-remap")
}

base {
    archivesName = "gewebe-showcase"
}

loom {
    splitEnvironmentSourceSets()
    mods {
        register("gewebe-showcase") {
            sourceSet(sourceSets.main.get())
            sourceSet(sourceSets["client"])
        }
    }
}

sourceSets["client"].java.srcDir("src/shared/java")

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

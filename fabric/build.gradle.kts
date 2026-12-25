plugins {
    id("gewebe.java")
    `java-library`
    `maven-publish`
    id("net.fabricmc.fabric-loom-remap")
}

base {
    archivesName = "gewebe-fabric"
}

loom {
    splitEnvironmentSourceSets()
    mods {
        register("gewebe") {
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
    api(project(":core"))
    api(project(":script"))
    include(project(":core"))
    include(project(":script"))
    "clientCompileOnly"(libs.jspecify)
}

java {
    withSourcesJar()
}

tasks.processResources {
    val version = project.version.toString()
    inputs.property("version", version)
    filesMatching("fabric.mod.json") {
        expand("version" to version)
    }
}

publishing {
    publications {
        register<MavenPublication>("mod") {
            from(components["java"])
            artifactId = "gewebe-fabric"
        }
    }
}

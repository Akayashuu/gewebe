plugins {
    id("marquetry.java")
    `java-library`
    `maven-publish`
    alias(libs.plugins.fabric.loom)
}

base {
    archivesName = "marquetry-fabric"
}

loom {
    splitEnvironmentSourceSets()
    mods {
        register("marquetry") {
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
            artifactId = "marquetry-fabric"
        }
    }
}

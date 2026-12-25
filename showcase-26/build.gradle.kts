plugins {
    id("gewebe.java")
    id("net.fabricmc.fabric-loom")
}

base {
    archivesName = "gewebe-showcase-26"
}

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(libs.versions.newer.java.get())
    }
}

tasks.withType<JavaCompile>().configureEach {
    options.release = libs.versions.newer.java.get().toInt()
    options.compilerArgs.add("-Xlint:-classfile")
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

sourceSets["client"].apply {
    java.srcDir("../showcase/src/shared/java")
    resources.srcDir("../showcase/src/client/resources")
}

dependencies {
    minecraft(libs.newer.minecraft)
    implementation(libs.newer.fabric.loader)
    implementation(libs.newer.fabric.api)
    compileOnly(libs.errorprone.annotations)
    "clientImplementation"(project(":fabric-26")) {
        attributes {
            attribute(LibraryElements.LIBRARY_ELEMENTS_ATTRIBUTE, objects.named(LibraryElements.JAR))
        }
    }
    "clientCompileOnly"(libs.jspecify)
}

spotless {
    java {
        target("src/**/*.java")
    }
}

tasks.processResources {
    val version = project.version.toString()
    inputs.property("version", version)
    filesMatching("fabric.mod.json") {
        expand("version" to version)
    }
}

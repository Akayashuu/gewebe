plugins {
    id("gewebe.java")
    `java-library`
    `maven-publish`
    id("net.fabricmc.fabric-loom")
}

base {
    archivesName = "gewebe-fabric-26"
}

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(libs.versions.newer.java.get())
    }
    withSourcesJar()
}

tasks.withType<JavaCompile>().configureEach {
    options.release = libs.versions.newer.java.get().toInt()
    options.compilerArgs.add("-Xlint:-classfile")
}

loom {
    splitEnvironmentSourceSets()
    accessWidenerPath = file("src/main/resources/gewebe.accesswidener")
    mods {
        register("gewebe") {
            sourceSet(sourceSets.main.get())
            sourceSet(sourceSets["client"])
        }
    }
}

sourceSets["client"].apply {
    java.srcDir("../fabric/src/shared/java")
    resources.srcDir("../fabric/src/client/resources")
}

sourceSets.test {
    compileClasspath += sourceSets["client"].output + sourceSets["client"].compileClasspath
    runtimeClasspath += sourceSets["client"].output + sourceSets["client"].runtimeClasspath
}

dependencies {
    minecraft(libs.newer.minecraft)
    implementation(libs.newer.fabric.loader)
    implementation(libs.newer.fabric.api)
    compileOnly(libs.errorprone.annotations)
    api(project(":core"))
    api(project(":script"))
    include(project(":core"))
    include(project(":script"))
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

publishing {
    publications {
        register<MavenPublication>("mod") {
            from(components["java"])
            artifactId = "gewebe-fabric-26"
        }
    }
}

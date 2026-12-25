plugins {
    id("gewebe.tool")
}

application {
    mainClass = "io.github.akayashuu.gewebe.commentcheck.Main"
}

val checkComments = tasks.register<JavaExec>("checkComments") {
    description = "Refuses every comment and every in-source silencer the Java book forbids, in the projects that follow it."
    group = "verification"
    classpath = sourceSets.main.get().runtimeClasspath
    mainClass = application.mainClass
    args(
        listOf(
            "core", "script", "raster", "preview",
            "fabric", "fabric-26", "showcase", "showcase-26", "tools/commentcheck",
        )
            .map { layout.settingsDirectory.dir(it).asFile.absolutePath },
    )
}

tasks.named("check") {
    dependsOn(checkComments)
}

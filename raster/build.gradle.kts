plugins {
    id("vitrail.java")
    `java-library`
    application
}

application {
    mainClass = "dev.vsk.vitrail.raster.Main"
}

dependencies {
    api(project(":core"))
}

plugins {
    id("marquetry.tool")
}

application {
    mainClass = "io.github.akayashuu.marquetry.preview.Main"
}

dependencies {
    implementation(project(":raster"))
    implementation(project(":script"))
}

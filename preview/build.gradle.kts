plugins {
    id("gewebe.tool")
}

application {
    mainClass = "io.github.akayashuu.gewebe.preview.Main"
}

dependencies {
    implementation(project(":raster"))
    implementation(project(":script"))
}

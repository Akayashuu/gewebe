plugins {
    `kotlin-dsl`
}

dependencies {
    implementation(pluginMarker(libs.plugins.spotless))
    implementation(pluginMarker(libs.plugins.errorprone))
}

fun pluginMarker(plugin: Provider<PluginDependency>): Provider<String> =
    plugin.map { "${it.pluginId}:${it.pluginId}.gradle.plugin:${it.version.requiredVersion}" }

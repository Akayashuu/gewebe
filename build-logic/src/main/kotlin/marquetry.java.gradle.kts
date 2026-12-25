import net.ltgt.gradle.errorprone.CheckSeverity
import net.ltgt.gradle.errorprone.errorprone

plugins {
    java
    checkstyle
    id("com.diffplug.spotless")
    id("net.ltgt.errorprone")
}

group = "io.github.akayashuu.marquetry"
version = "0.2.0"

val libs = versionCatalogs.named("libs")

fun library(alias: String): Provider<MinimalExternalModuleDependency> = libs.findLibrary(alias).get()

fun version(alias: String): String = libs.findVersion(alias).get().requiredVersion

repositories {
    mavenCentral()
}

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(version("java"))
    }
}

dependencies {
    compileOnly(library("jspecify"))
    testCompileOnly(library("jspecify"))
    errorprone(library("errorprone-core"))
    errorprone(library("nullaway"))
    testImplementation(library("junit-jupiter"))
    testImplementation(library("assertj-core"))
    testImplementation(library("archunit-junit"))
    testRuntimeOnly(library("junit-platform-launcher"))
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.release = version("java").toInt()
    options.compilerArgs.addAll(listOf("-Xlint:all,-serial", "-Werror", "-parameters"))
    options.errorprone {
        disableWarningsInGeneratedCode = true
        error("NullAway")
        option("NullAway:OnlyNullMarked", "true")
        option("NullAway:JSpecifyMode", "true")
        listOf(
            "BooleanParameter",
            "CatchingUnchecked",
            "FieldCanBeFinal",
            "InterfaceWithOnlyStatics",
            "InterruptedExceptionSwallowed",
            "PrivateConstructorForUtilityClass",
            "SystemExitOutsideMain",
            "ThrowsUncheckedException",
            "UnnecessaryDefaultInEnumSwitch",
            "UnusedException",
            "UseEnumSwitch",
        ).forEach { check(it, CheckSeverity.ERROR) }
    }
}

tasks.withType<Test>().configureEach {
    useJUnitPlatform()
    failOnNoDiscoveredTests = true
    systemProperty("junit.jupiter.execution.order.random.seed", System.currentTimeMillis().toString())
    systemProperty("junit.jupiter.testmethod.order.default", "org.junit.jupiter.api.MethodOrderer\$Random")
}

checkstyle {
    toolVersion = version("checkstyle")
    configFile = rootProject.file("config/checkstyle/checkstyle.xml")
    maxWarnings = 0
}

spotless {
    java {
        googleJavaFormat(version("google-java-format")).aosp().reflowLongStrings()
        removeUnusedImports()
        formatAnnotations()
    }
}

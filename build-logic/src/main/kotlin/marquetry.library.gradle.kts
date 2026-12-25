plugins {
    id("marquetry.java")
    `java-library`
    `maven-publish`
}

java {
    withSourcesJar()
    withJavadocJar()
}

base {
    archivesName = "marquetry-${project.name}"
}

tasks.withType<Javadoc>().configureEach {
    (options as StandardJavadocDocletOptions).addBooleanOption("Xdoclint:all,-missing", true)
    options.encoding = "UTF-8"
}

publishing {
    publications {
        register<MavenPublication>("library") {
            from(components["java"])
            artifactId = "marquetry-${project.name}"
            pom {
                name = "Marquetry ${project.name}"
                description = "Interfaces written in HTML, CSS and JavaScript, without a browser."
                url = "https://github.com/Akayashuu/marquetry"
                licenses {
                    license {
                        name = "MIT"
                        url = "https://opensource.org/license/mit"
                    }
                }
                scm {
                    url = "https://github.com/Akayashuu/marquetry"
                    connection = "scm:git:https://github.com/Akayashuu/marquetry.git"
                }
                developers {
                    developer {
                        id = "Akayashuu"
                    }
                }
            }
        }
    }
}

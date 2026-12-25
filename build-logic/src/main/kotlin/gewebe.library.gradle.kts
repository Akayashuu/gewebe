plugins {
    id("gewebe.java")
    `java-library`
    `maven-publish`
}

java {
    withSourcesJar()
    withJavadocJar()
}

base {
    archivesName = "gewebe-${project.name}"
}

tasks.withType<Javadoc>().configureEach {
    (options as StandardJavadocDocletOptions).addBooleanOption("Xdoclint:all,-missing", true)
    options.encoding = "UTF-8"
}

publishing {
    publications {
        register<MavenPublication>("library") {
            from(components["java"])
            artifactId = "gewebe-${project.name}"
            pom {
                name = "Gewebe ${project.name}"
                description = "Interfaces written in HTML, CSS and JavaScript, without a browser."
                url = "https://github.com/Akayashuu/gewebe"
                licenses {
                    license {
                        name = "MIT"
                        url = "https://opensource.org/license/mit"
                    }
                }
                scm {
                    url = "https://github.com/Akayashuu/gewebe"
                    connection = "scm:git:https://github.com/Akayashuu/gewebe.git"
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

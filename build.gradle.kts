plugins {
    `java-library`
    `maven-publish`
    id("io.freefair.lombok") version "8.14"
    id("com.gradleup.shadow") version "9.1.0"
}

repositories {
    mavenLocal()
    mavenCentral()
}

java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(21))
}

dependencies {
    api("dev.morphia.morphia:morphia-core:2.5.2")
    implementation("org.jetbrains:annotations:26.0.2")
    implementation("org.reflections:reflections:0.10.2")
    compileOnly("com.google.guava:guava:33.3.1-jre")
    compileOnly("com.google.code.gson:gson:2.10.1")
    compileOnly("net.kyori:adventure-text-minimessage:4.24.0")
    compileOnly("net.kyori:adventure-text-serializer-gson:4.24.0")
    compileOnly("net.kyori:adventure-text-serializer-plain:4.24.0")
    compileOnly("net.kyori:adventure-text-serializer-legacy:4.24.0")
}

group = "gg.mylittleplanet"
version = "0.1-SNAPSHOT"
description = "commons"
java.sourceCompatibility = JavaVersion.VERSION_21

publishing {
    publications {
        create<MavenPublication>("maven") {
            groupId = group.toString()
            artifactId = rootProject.name
            version = version
            from(components["java"])
        }
    }
}

tasks {
    shadowJar {
        relocate("dev.morphia", "gg.mylittleplanet.morphia")
        relocate("org.reflections", "gg.mylittleplanet.reflections")
    }

    build {
        dependsOn(shadowJar)
    }

    compileJava {
        options.encoding = Charsets.UTF_8.name()

        options.release.set(21)
    }
    javadoc {
        options.encoding = Charsets.UTF_8.name()
    }
}

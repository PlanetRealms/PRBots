plugins {
    `maven-publish`
    `java-library`
    application
    id("io.freefair.lombok") version "8.14"
    id("com.gradleup.shadow") version "9.1.0"
}

repositories {
    mavenCentral()
    maven("https://repo.opencollab.dev/main/") {
        name = "opencollab"
    }
}

dependencies {
    implementation("org.geysermc.mcprotocollib:protocol:1.21.4-SNAPSHOT")
    implementation("org.slf4j:slf4j-simple:2.0.17")
    implementation("net.kyori:adventure-text-serializer-plain:4.24.0")
}

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(21))
    }
}

group = "com.planetrealms"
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
        relocate("org.geysermc.mcprotocollib", "com.planetrealms.mcprotocollib")
    }

    build {
        dependsOn(shadowJar)
    }
}

application {
    mainClass.set("com.planetrealms.bots.Main")
}

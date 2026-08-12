plugins {
    `maven-publish`
    `java-library`
    application
    id("io.freefair.lombok") version "9.5.0"
    id("com.gradleup.shadow") version "9.6.0"
}

repositories {
    mavenCentral()
    maven("https://repo.opencollab.dev/main/") {
        name = "opencollab"
    }
}

val javaVersion = 25

dependencies {
    implementation("org.geysermc.mcprotocollib:protocol:1.21.11-SNAPSHOT")
    implementation("org.slf4j:slf4j-simple:2.0.17")
    implementation("net.kyori:adventure-text-serializer-plain:5.2.0")
}

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(javaVersion))
    }
}

group = "com.planetrealms"
version = "0.1-SNAPSHOT"
description = "commons"

publishing {
    publications {
        create<MavenPublication>("shadow") {
            from(components["shadow"])
            groupId = group.toString()
            // Doing this to fix my local issue where IDE doesn't resolve it correctly in other projects
            artifactId = rootProject.name + "-shadow"
            version = version.toString()
        }
    }
}

tasks {
    jar {
        enabled = false
    }
    
    shadowJar {
        archiveClassifier.set("shadow")
        relocate("org.geysermc.mcprotocollib", "com.planetrealms.mcprotocollib")
    }

    build {
        dependsOn(shadowJar)
    }
}

application {
    mainClass.set("com.planetrealms.bots.Main")
}

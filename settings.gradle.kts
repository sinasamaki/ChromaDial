pluginManagement {
    repositories {
        google()
        // Google's mirror of Maven Central, tried first. Central rate-limits shared IPs such as CI
        // runners and often answers 404 instead of 429, which Gradle takes as "doesn't exist".
        maven("https://maven-central.storage-download.googleapis.com/maven2/")
        mavenCentral()
        gradlePluginPortal()
    }
}

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

dependencyResolutionManagement {
    repositories {
        google()
        // Mirror of Maven Central, see above.
        maven("https://maven-central.storage-download.googleapis.com/maven2/")
        mavenCentral()
    }
}

rootProject.name = "ChromaDial"
include(":library")
include(":sample")
include(":recordings")
include(":web")

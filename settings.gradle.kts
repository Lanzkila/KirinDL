pluginManagement {
    repositories {
        gradlePluginPortal()
        google()
        // Google-hosted Maven Central mirror reduces CI failures when Maven Central rate-limits requests.
        maven {
            name = "GoogleMavenCentralMirror"
            url = uri("https://maven-central.storage-download.googleapis.com/maven2/")
        }
        mavenCentral()
    }
}
plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version("1.0.0")
    id("com.gradle.develocity") version("4.4.2")
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        // Keep Maven Central as fallback; use its Google Cloud mirror first for CI dependency downloads.
        maven {
            name = "GoogleMavenCentralMirror"
            url = uri("https://maven-central.storage-download.googleapis.com/maven2/")
        }
        mavenCentral()
        mavenLocal()
    }
}

develocity {
    buildScan {
        termsOfUseUrl.set("https://gradle.com/help/legal-terms-of-use")
        termsOfUseAgree.set("yes")
        
        // Publish to scans.gradle.com
        publishing.onlyIf { true }
        
        // Add build metadata
        tag(if (System.getenv("CI") != null) "CI" else "Local")
        
        // Capture additional info in CI
        if (System.getenv("CI") != null) {
            tag("GitHub-Actions")
            System.getenv("GITHUB_RUN_ID")?.let { value("GitHub Run ID", it) }
            System.getenv("GITHUB_REF_NAME")?.let { value("Git Branch", it) }
        }
    }
}

rootProject.name = "KirinDL"
include (":app")
include(":color")
// Repositories are limited to Google's Maven, Maven Central, and (for plugins
// only) the Gradle plugin portal (spec section 10). Projects may not declare
// their own.
pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode = RepositoriesMode.FAIL_ON_PROJECT_REPOS
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "yawta"

include(":app")

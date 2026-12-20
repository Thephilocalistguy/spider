pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "MilesMoralesAndroidLauncher"

include(":app")
include(":core-model")
include(":core-game-detection")
include(":core-verification")
include(":core-hardware")
include(":core-runtime")
include(":core-config")
include(":core-diagnostics")

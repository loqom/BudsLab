pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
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

rootProject.name = "BudsLab"

include(":app")
include(":audio-engine")
include(":domain")
include(":data")
include(":core:common")
include(":core:design")
include(":core:database")
include(":core:bluetooth")
include(":core:audio")
include(":core:permissions")
include(":feature:dashboard")
include(":feature:soundstudio")
include(":feature:audiolab")
include(":feature:devicecontrol")
include(":feature:musicplayer")
include(":feature:presets")
include(":feature:calibration")
include(":feature:diagnostics")
include(":feature:settings")

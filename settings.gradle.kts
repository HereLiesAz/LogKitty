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
        exclusiveContent {
            forRepository { maven { url = uri("https://raw.githubusercontent.com/HereLiesAz/AzNavRail/update-maven/") } }
            filter { includeModule("com.github.HereLiesAz.AzNavRail", "aznavrail-updates-compat"); includeModule("com.github.HereLiesAz.AzNavRail", "aznavrail-updates-play-compat") }
        }
        maven { url = uri("https://jitpack.io") }
    }
}

rootProject.name = "LogKitty"
include(":app")
include(":core")
include(":feature:stats")

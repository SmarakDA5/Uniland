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

rootProject.name = "Uniland"

include(
    ":app",
    ":core:common",
    ":core:communication",
    ":core:datastore",
    ":core:design",
    ":core:permissions",
    ":core:rust",
    ":feature:overlay",
    ":feature:media",
    ":feature:notifications",
    ":feature:calls",
    ":feature:dragdrop",
    ":feature:settings",
)

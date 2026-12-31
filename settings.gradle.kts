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

rootProject.name = "MyFitRoutine"

include(
    ":app",
    ":core:common",
    ":core:database",
    ":core:network",
    ":core:designsystem",
    ":domain",
    ":data",
    ":feature:dashboard",
    ":feature:workout",
    ":feature:exercises",
    ":feature:boxing",
    ":feature:timer",
    ":feature:alarms",
    ":feature:progress",
    ":feature:profile"
)

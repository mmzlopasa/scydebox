pluginManagement {
    includeBuild("build-logic")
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

rootProject.name = "scydebox"

include(":app")
include(":core:designsystem", ":core:model", ":core:net", ":core:data", ":core:proto", ":core:diagnostics")
include(
    ":feature:home", ":feature:deck", ":feature:vitals", ":feature:media",
    ":feature:display", ":feature:settings", ":feature:pairing", ":feature:update",
)

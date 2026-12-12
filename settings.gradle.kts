pluginManagement {
    includeBuild("build-logic")
    repositories {
        google {
            mavenContent {
                includeGroupAndSubgroups("androidx")
                includeGroupAndSubgroups("com.android")
                includeGroupAndSubgroups("com.google")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google {
            mavenContent {
                includeGroupAndSubgroups("androidx")
                includeGroupAndSubgroups("com.android")
                includeGroupAndSubgroups("com.google")
            }
        }
        mavenCentral()
    }
}

rootProject.name = "Daylo"
enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

include(":androidApp")
include(":shared")

include(":core:common")
include(":core:designsystem")
include(":core:ui")
include(":core:database")
include(":core:datastore")
include(":core:reminders")
include(":core:backup")
include(":core:lock")
include(":core:testing")

include(":feature:today")
include(":feature:settings")
include(":feature:medicine:api")
include(":feature:medicine:impl")
include(":feature:water:api")
include(":feature:water:impl")
include(":feature:expenses:api")
include(":feature:expenses:impl")
include(":feature:bills:api")
include(":feature:bills:impl")
include(":feature:savings")
include(":feature:reading:api")
include(":feature:reading:impl")
include(":feature:notes")
include(":feature:workout")

include(":konsist")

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
include(":core:ai")
include(":core:testing")

include(":feature:today:domain")
include(":feature:today:data")
include(":feature:today:presentation")
include(":feature:settings:domain")
include(":feature:settings:data")
include(":feature:settings:presentation")
include(":feature:medicine:api")
include(":feature:medicine:domain")
include(":feature:medicine:data")
include(":feature:medicine:presentation")
include(":feature:water:api")
include(":feature:water:domain")
include(":feature:water:data")
include(":feature:water:presentation")
include(":feature:expenses:api")
include(":feature:expenses:domain")
include(":feature:expenses:data")
include(":feature:expenses:presentation")
include(":feature:bills:api")
include(":feature:bills:domain")
include(":feature:bills:data")
include(":feature:bills:presentation")
include(":feature:savings:api")
include(":feature:savings:domain")
include(":feature:savings:data")
include(":feature:savings:presentation")
include(":feature:reading:api")
include(":feature:reading:domain")
include(":feature:reading:data")
include(":feature:reading:presentation")
include(":feature:notes:api")
include(":feature:notes:domain")
include(":feature:notes:data")
include(":feature:notes:presentation")
include(":feature:workout:api")
include(":feature:workout:domain")
include(":feature:workout:data")
include(":feature:workout:presentation")
include(":feature:assistant:api")
include(":feature:assistant:domain")
include(":feature:assistant:data")
include(":feature:assistant:presentation")
include(":feature:prayer:api")
include(":feature:prayer:domain")
include(":feature:prayer:data")
include(":feature:prayer:presentation")
include(":feature:rituals:api")
include(":feature:rituals:domain")
include(":feature:rituals:data")
include(":feature:rituals:presentation")

include(":konsist")

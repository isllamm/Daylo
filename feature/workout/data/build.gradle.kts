plugins {
    id("daylo.feature.data")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(projects.feature.workout.domain)
            api(projects.feature.workout.api)
            implementation(projects.core.database)
            implementation(projects.core.datastore)
        }
    }
}

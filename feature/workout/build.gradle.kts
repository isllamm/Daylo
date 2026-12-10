plugins {
    id("daylo.feature")
}

// Workouts: exercises, sets and the rest timer. Nothing else reads them, so there is no api module.
kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(projects.core.database)
            implementation(projects.core.datastore)
        }
    }
}

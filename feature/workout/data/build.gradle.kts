plugins {
    id("daylo.feature.data")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(projects.feature.workout.domain)
            implementation(projects.core.database)
            implementation(projects.core.datastore)
        }
    }
}

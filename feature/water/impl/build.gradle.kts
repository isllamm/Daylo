plugins {
    id("daylo.feature")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(projects.feature.water.api)
            implementation(projects.core.database)
            implementation(projects.core.datastore)
            implementation(projects.core.reminders)
        }
    }
}

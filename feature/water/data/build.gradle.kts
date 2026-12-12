plugins {
    id("daylo.feature.data")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(projects.feature.water.domain)
            api(projects.feature.water.api)
            implementation(projects.core.database)
            implementation(projects.core.datastore)
            implementation(projects.core.reminders)
        }
    }
}

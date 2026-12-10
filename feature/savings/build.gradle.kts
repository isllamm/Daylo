plugins {
    id("daylo.feature")
}

// Savings goals. Nothing else reads them yet, so there is no api module.
kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(projects.core.database)
        }
    }
}

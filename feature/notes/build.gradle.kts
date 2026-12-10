plugins {
    id("daylo.feature")
}

// Notes and links. Nothing else reads them, so there is no api module.
kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(projects.core.database)
        }
    }
}

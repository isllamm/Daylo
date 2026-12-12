plugins {
    id("daylo.feature.data")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(projects.feature.notes.domain)
            implementation(projects.core.database)
        }
    }
}

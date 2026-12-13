plugins {
    id("daylo.feature.data")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(projects.feature.notes.domain)
            api(projects.feature.notes.api)
            implementation(projects.core.database)
        }
    }
}

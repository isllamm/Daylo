plugins {
    id("daylo.feature")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(projects.feature.reading.api)
            implementation(projects.core.database)
        }
    }
}

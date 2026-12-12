plugins {
    id("daylo.feature.data")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(projects.feature.reading.domain)
            api(projects.feature.reading.api)
            implementation(projects.core.database)
        }
    }
}

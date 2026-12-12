plugins {
    id("daylo.feature.domain")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(projects.feature.reading.api)
        }
    }
}

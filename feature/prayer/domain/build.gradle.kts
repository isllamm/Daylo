plugins {
    id("daylo.feature.domain")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(projects.feature.prayer.api)
        }
    }
}

plugins {
    id("daylo.feature.data")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(projects.feature.rituals.domain)
            api(projects.feature.rituals.api)
            implementation(projects.core.database)
        }
    }
}

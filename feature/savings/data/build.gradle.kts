plugins {
    id("daylo.feature.data")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(projects.feature.savings.domain)
            api(projects.feature.savings.api)
            implementation(projects.core.database)
        }
    }
}

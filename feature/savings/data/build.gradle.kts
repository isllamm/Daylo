plugins {
    id("daylo.feature.data")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(projects.feature.savings.domain)
            implementation(projects.core.database)
        }
    }
}

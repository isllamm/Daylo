plugins {
    id("daylo.feature")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(projects.feature.expenses.api)
            implementation(projects.core.database)
        }
    }
}

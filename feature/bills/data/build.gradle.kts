plugins {
    id("daylo.feature.data")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(projects.feature.bills.domain)
            api(projects.feature.bills.api)
            // Mark paid writes an expense through the expenses api.
            implementation(projects.feature.expenses.api)
            implementation(projects.core.database)
        }
    }
}

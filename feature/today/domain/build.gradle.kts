plugins {
    id("daylo.feature.domain")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(projects.feature.medicine.api)
            api(projects.feature.water.api)
            api(projects.feature.expenses.api)
            api(projects.feature.bills.api)
            api(projects.feature.reading.api)
            api(projects.feature.prayer.api)
            api(projects.feature.rituals.api)
        }
    }
}

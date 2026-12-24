plugins {
    id("daylo.feature.data")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(projects.feature.today.domain)
            implementation(projects.feature.medicine.api)
            implementation(projects.feature.water.api)
            implementation(projects.feature.expenses.api)
            implementation(projects.feature.bills.api)
            implementation(projects.feature.reading.api)
            implementation(projects.feature.prayer.api)
            implementation(projects.feature.rituals.api)
            implementation(projects.core.reminders)
        }
    }
}

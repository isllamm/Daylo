plugins {
    id("daylo.feature.data")
    alias(libs.plugins.kotlin.serialization)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(projects.feature.assistant.domain)
            api(projects.feature.assistant.api)
            implementation(projects.core.ai)
            implementation(projects.feature.medicine.api)
            implementation(projects.feature.water.api)
            implementation(projects.feature.expenses.api)
            implementation(projects.feature.bills.api)
            implementation(projects.feature.reading.api)
            implementation(projects.feature.notes.api)
            implementation(projects.feature.savings.api)
            implementation(projects.feature.workout.api)
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.filekit.core)
            implementation(libs.filekit.dialogs)
        }
    }
}

plugins {
    id("daylo.kmp.compose")
}

kotlin {
    listOf(iosArm64(), iosSimulatorArm64()).forEach { target ->
        target.binaries.framework {
            baseName = "Shared"
            isStatic = true
        }
    }

    sourceSets {
        commonMain.dependencies {
            implementation(projects.core.common)
            api(projects.core.ui)
            implementation(projects.core.designsystem)
            implementation(projects.core.database)
            implementation(projects.core.datastore)
            implementation(projects.core.ai)
            implementation(projects.feature.medicine.api)
            implementation(projects.feature.water.api)
            implementation(projects.feature.expenses.api)
            implementation(projects.feature.bills.api)
            implementation(projects.feature.reading.api)
            implementation(projects.feature.notes.api)
            implementation(projects.feature.prayer.api)
            implementation(projects.feature.rituals.api)
            implementation(projects.feature.savings.api)
            implementation(projects.feature.workout.api)
            implementation(projects.feature.assistant.api)
            implementation(projects.feature.assistant.domain)
            implementation(projects.feature.assistant.data)
            implementation(projects.feature.assistant.presentation)
            implementation(projects.feature.today.data)
            implementation(projects.feature.today.presentation)
            implementation(projects.feature.settings.data)
            implementation(projects.feature.settings.presentation)
            implementation(projects.feature.medicine.data)
            implementation(projects.feature.medicine.presentation)
            implementation(projects.feature.water.data)
            implementation(projects.feature.water.presentation)
            implementation(projects.feature.expenses.data)
            implementation(projects.feature.expenses.presentation)
            implementation(projects.feature.bills.data)
            implementation(projects.feature.bills.presentation)
            implementation(projects.feature.savings.data)
            implementation(projects.feature.savings.presentation)
            implementation(projects.feature.reading.data)
            implementation(projects.feature.reading.presentation)
            implementation(projects.feature.notes.data)
            implementation(projects.feature.notes.presentation)
            implementation(projects.feature.workout.data)
            implementation(projects.feature.workout.presentation)
            implementation(projects.feature.prayer.data)
            implementation(projects.feature.prayer.presentation)
            implementation(projects.feature.rituals.domain)
            implementation(projects.feature.rituals.data)
            implementation(projects.feature.rituals.presentation)
            // api: the Android app hands the open screen to the reminders module (notification permission).
            api(projects.core.reminders)
            // api: the Android app connects the backup file screens to its activity.
            api(projects.core.backup)
            // api: the Android app connects the unlock prompt to its activity.
            api(projects.core.lock)

            implementation(libs.navigation3.ui)
            implementation(libs.lifecycle.viewmodel.navigation3)
            implementation(libs.lifecycle.viewmodel.compose)
            implementation(libs.lifecycle.runtime.compose)
            implementation(project.dependencies.platform(libs.koin.bom))
            implementation(libs.koin.core)
            implementation(libs.koin.compose)
            implementation(libs.koin.compose.viewmodel)
        }
        androidMain.dependencies {
            // The Today widget on the home screen.
            implementation(libs.glance.appwidget)
            implementation(project.dependencies.platform(libs.koin.bom))
            implementation(libs.koin.android)
        }
        commonTest.dependencies {
            implementation(projects.core.testing)
        }
        jvmTest.dependencies {
            implementation(project.dependencies.platform(libs.koin.bom))
            implementation(libs.koin.test)
        }
    }
}

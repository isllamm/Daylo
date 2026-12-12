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
            implementation(projects.core.ui)
            implementation(projects.core.designsystem)
            implementation(projects.core.database)
            implementation(projects.core.datastore)
            implementation(projects.feature.today)
            implementation(projects.feature.settings)
            implementation(projects.feature.medicine.impl)
            implementation(projects.feature.water.impl)
            implementation(projects.feature.expenses.impl)
            implementation(projects.feature.bills.impl)
            implementation(projects.feature.savings)
            implementation(projects.feature.reading.impl)
            implementation(projects.feature.notes)
            implementation(projects.feature.workout)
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
            // The app graph type is part of this module's public API, so the app modules need to see it.
            api(libs.metrox.viewmodel.compose)
        }
        androidMain.dependencies {
            // The Today widget on the home screen.
            implementation(libs.glance.appwidget)
        }
        commonTest.dependencies {
            implementation(projects.core.testing)
        }
    }
}

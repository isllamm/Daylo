plugins {
    id("daylo.feature.data")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(projects.feature.expenses.domain)
            api(projects.feature.expenses.api)
            implementation(projects.core.database)
            implementation(projects.core.datastore)
            // Receipt photos: the camera, the photo picker, and the app's own folder.
            implementation(libs.filekit.core)
            implementation(libs.filekit.dialogs)
        }
    }
}

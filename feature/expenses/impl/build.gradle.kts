plugins {
    id("daylo.feature")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(projects.feature.expenses.api)
            implementation(projects.core.database)
            // Receipt photos: the camera, the photo picker, and the app's own folder.
            implementation(libs.filekit.core)
            implementation(libs.filekit.dialogs)
        }
    }
}

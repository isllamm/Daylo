plugins {
    id("daylo.kmp.library")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(projects.core.common)
            // api: the app graph must see DataStore<Preferences> to wire it.
            api(libs.datastore.preferences.core)
            implementation(libs.okio)
        }
    }
}

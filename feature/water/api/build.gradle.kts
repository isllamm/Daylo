plugins {
    id("daylo.kmp.library")
}

// What other features may know about water: plain models and one small interface. No UI, no database.
kotlin {
    sourceSets {
        commonMain.dependencies {
            api(projects.core.common)
        }
    }
}

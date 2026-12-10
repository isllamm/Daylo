plugins {
    id("daylo.kmp.library")
}

// What other features may know: plain models and small interfaces. No UI, no database.
kotlin {
    sourceSets {
        commonMain.dependencies {
            api(projects.core.common)
        }
    }
}

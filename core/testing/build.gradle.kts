plugins {
    id("daylo.kmp.library")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(projects.core.common)
            api(projects.core.reminders)
            api(libs.kotlinx.coroutines.test)
        }
    }
}

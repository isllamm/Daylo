plugins {
    id("daylo.kmp.compose")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(projects.core.common)
            api(libs.lifecycle.viewmodel)
            api(libs.lifecycle.runtime.compose)
        }
    }
}

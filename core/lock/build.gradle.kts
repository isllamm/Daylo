plugins {
    id("daylo.kmp.compose")
}

// App lock: asks for the fingerprint, face or screen lock with the phone's own prompt. No extra libraries.
kotlin {
    sourceSets {
        commonMain.dependencies {
            api(projects.core.common)
            implementation(projects.core.ui)
            implementation(projects.core.datastore)
            implementation(project.dependencies.platform(libs.koin.bom))
            implementation(libs.koin.core)
        }
        androidMain.dependencies {
            api(libs.androidx.activity)
            implementation(libs.koin.android)
        }
        commonTest.dependencies {
            implementation(projects.core.testing)
        }
    }
}

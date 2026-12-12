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
        }
        androidMain.dependencies {
            api(libs.androidx.activity)
        }
        commonTest.dependencies {
            implementation(projects.core.testing)
        }
    }
}

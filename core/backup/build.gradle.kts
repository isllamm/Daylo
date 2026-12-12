plugins {
    id("daylo.kmp.library")
    alias(libs.plugins.kotlin.serialization)
}

// Export and import of the whole app as one file locked with a passphrase.
kotlin {
    sourceSets {
        commonMain.dependencies {
            api(projects.core.common)
            implementation(projects.core.database)
            implementation(projects.core.datastore)
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.cryptography.core)
            implementation(libs.cryptography.provider.optimal)
            implementation(libs.filekit.core)
            implementation(libs.filekit.dialogs)
            implementation(libs.okio)
            implementation(project.dependencies.platform(libs.koin.bom))
            implementation(libs.koin.core)
        }
        androidMain.dependencies {
            // FileKit opens the system file screens from the open activity.
            api(libs.androidx.activity)
        }
        commonTest.dependencies {
            implementation(projects.core.testing)
        }
        jvmTest.dependencies {
            implementation(libs.sqlite.bundled)
        }
    }
}

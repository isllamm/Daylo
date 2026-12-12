import com.android.build.api.dsl.KotlinMultiplatformAndroidLibraryExtension

plugins {
    id("daylo.kmp.library")
}

kotlin {
    // The Android side has its own notification icon in res/.
    extensions.configure<KotlinMultiplatformAndroidLibraryExtension> {
        androidResources.enable = true
    }

    sourceSets {
        commonMain.dependencies {
            api(projects.core.common)
            implementation(projects.core.database)
            implementation(project.dependencies.platform(libs.koin.bom))
            implementation(libs.koin.core)
        }
        androidMain.dependencies {
            // Asks for the notification permission from the open screen.
            api(libs.androidx.activity)
            implementation(libs.koin.android)
        }
        commonTest.dependencies {
            implementation(projects.core.testing)
        }
    }
}

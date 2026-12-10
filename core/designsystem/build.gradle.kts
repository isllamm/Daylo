plugins {
    id("daylo.kmp.compose")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(libs.haze)
            implementation(libs.haze.glass)
        }
    }
}

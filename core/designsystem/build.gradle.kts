plugins {
    id("daylo.kmp.compose")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(libs.kotlinx.datetime)
            implementation(libs.haze)
            implementation(libs.haze.glass)
        }
    }
}

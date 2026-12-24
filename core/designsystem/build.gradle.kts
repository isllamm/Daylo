plugins {
    id("daylo.kmp.compose")
}

kotlin {
    applyDefaultHierarchyTemplate()
    compilerOptions {
        optIn.add("dev.glint.compose.core.ExperimentalGlintApi")
    }
    sourceSets {
        commonMain.dependencies {
            api(libs.kotlinx.datetime)
        }
        val mobileMain = create("mobileMain") {
            dependsOn(commonMain.get())
            dependencies {
                implementation(libs.glint)
            }
        }
        androidMain.get().dependsOn(mobileMain)
        iosMain.get().dependsOn(mobileMain)
    }
}

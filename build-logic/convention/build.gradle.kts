plugins {
    `kotlin-dsl`
}

group = "app.daylo.buildlogic"

dependencies {
    compileOnly(libs.android.gradlePlugin)
    compileOnly(libs.kotlin.gradlePlugin)
    compileOnly(libs.compose.gradlePlugin)
}

gradlePlugin {
    plugins {
        register("kmpLibrary") {
            id = "daylo.kmp.library"
            implementationClass = "KmpLibraryConventionPlugin"
        }
        register("kmpCompose") {
            id = "daylo.kmp.compose"
            implementationClass = "KmpComposeConventionPlugin"
        }
        register("feature") {
            id = "daylo.feature"
            implementationClass = "FeatureConventionPlugin"
        }
    }
}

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
        register("featureDomain") {
            id = "daylo.feature.domain"
            implementationClass = "FeatureDomainConventionPlugin"
        }
        register("featureData") {
            id = "daylo.feature.data"
            implementationClass = "FeatureDataConventionPlugin"
        }
        register("featurePresentation") {
            id = "daylo.feature.presentation"
            implementationClass = "FeaturePresentationConventionPlugin"
        }
    }
}

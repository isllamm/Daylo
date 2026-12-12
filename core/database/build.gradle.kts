plugins {
    id("daylo.kmp.library")
    alias(libs.plugins.ksp)
    alias(libs.plugins.room3)
    // Tables are written to the backup file as JSON.
    alias(libs.plugins.kotlin.serialization)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(projects.core.common)
            api(libs.room3.runtime)
            implementation(libs.sqlite.bundled)
            api(libs.kotlinx.serialization.json)
            implementation(project.dependencies.platform(libs.koin.bom))
            implementation(libs.koin.core)
        }
        androidMain.dependencies {
            implementation(libs.koin.android)
        }
    }
}

room3 {
    schemaDirectory("$projectDir/schemas")
}

dependencies {
    listOf("kspAndroid", "kspJvm", "kspIosArm64", "kspIosSimulatorArm64").forEach { config ->
        add(config, libs.room3.compiler)
    }
}

plugins {
    id("daylo.feature.data")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(projects.feature.prayer.domain)
            api(projects.feature.prayer.api)
            implementation(projects.core.database)
            implementation(projects.core.datastore)
            implementation(projects.core.reminders)
        }
        jvmTest.dependencies {
            implementation(libs.sqlite.bundled)
        }
    }
}

plugins {
    alias(libs.plugins.kotlin.jvm)
}

dependencies {
    testImplementation(libs.konsist)
    testImplementation(kotlin("test-junit"))
}

tasks.test {
    useJUnit()
    // These tests read the whole project's source, which Gradle can't see as inputs, so always run them.
    outputs.upToDateWhen { false }
}

import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

/**
 * Presentation layer for a feature: Compose UI, pure-Kotlin UDF Stores, thin ViewModels, and Koin UI bindings.
 * Never depends on :data or :core:database (enforced by Gradle and Konsist).
 */
class FeaturePresentationConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply(KmpComposeConventionPlugin::class.java)

        extensions.configure<KotlinMultiplatformExtension> {
            sourceSets.getByName("commonMain").dependencies {
                implementation(project(":core:common"))
                implementation(project(":core:ui"))
                implementation(project(":core:designsystem"))
                implementation(libs.lib("lifecycle-viewmodel-compose"))
                implementation(libs.lib("lifecycle-runtime-compose"))
                implementation(project.dependencies.platform(libs.lib("koin-bom")))
                implementation(libs.lib("koin-compose"))
                implementation(libs.lib("koin-compose-viewmodel"))
            }
            sourceSets.getByName("commonTest").dependencies {
                implementation(project(":core:testing"))
            }
        }
    }
}

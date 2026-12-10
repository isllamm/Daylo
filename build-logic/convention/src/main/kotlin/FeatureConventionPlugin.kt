import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

/**
 * A feature module: Compose UI + MVI base + design system + Metro ViewModels.
 * Features never depend on each other's code (Konsist checks this).
 */
class FeatureConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply(KmpComposeConventionPlugin::class.java)

        extensions.configure<KotlinMultiplatformExtension> {
            sourceSets.getByName("commonMain").dependencies {
                implementation(project(":core:common"))
                implementation(project(":core:ui"))
                implementation(project(":core:designsystem"))
                implementation(libs.lib("lifecycle-viewmodel-compose"))
                implementation(libs.lib("lifecycle-runtime-compose"))
                implementation(libs.lib("metrox-viewmodel-compose"))
            }
            sourceSets.getByName("commonTest").dependencies {
                implementation(project(":core:testing"))
            }
        }
    }
}

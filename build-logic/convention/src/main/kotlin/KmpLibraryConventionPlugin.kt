import com.android.build.api.dsl.KotlinMultiplatformAndroidLibraryExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinJvmCompilerOptions
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

/**
 * Base for every Kotlin Multiplatform module.
 * Targets: Android, iOS (device + Apple silicon simulator) and JVM.
 * The JVM target is only there for fast tests: `./gradlew jvmTest` runs every commonTest on the JVM.
 */
class KmpLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("org.jetbrains.kotlin.multiplatform")
        pluginManager.apply("com.android.kotlin.multiplatform.library")
        pluginManager.apply("dev.zacsweers.metro")

        extensions.configure<KotlinMultiplatformExtension> {
            extensions.configure<KotlinMultiplatformAndroidLibraryExtension> {
                namespace = dayloNamespace
                compileSdk {
                    version = release(libs.int("android-compileSdk")) { minorApiLevel = libs.int("android-compileSdkMinor") }
                }
                minSdk = libs.int("android-minSdk")
            }
            jvm()
            iosArm64()
            iosSimulatorArm64()

            compilerOptions {
                freeCompilerArgs.add("-Xexpect-actual-classes")
                optIn.addAll("kotlin.time.ExperimentalTime")
            }
            targets.configureEach {
                compilations.configureEach {
                    compileTaskProvider.configure {
                        compilerOptions {
                            if (this is KotlinJvmCompilerOptions) jvmTarget.set(JvmTarget.JVM_17)
                        }
                    }
                }
            }

            sourceSets.getByName("commonMain").dependencies {
                implementation(libs.lib("kotlinx-coroutines-core"))
            }
            sourceSets.getByName("commonTest").dependencies {
                implementation(kotlin("test"))
                implementation(libs.lib("kotlinx-coroutines-test"))
                implementation(libs.lib("turbine"))
            }
        }
    }
}

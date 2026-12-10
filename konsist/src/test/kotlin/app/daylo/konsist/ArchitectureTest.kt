package app.daylo.konsist

import com.lemonappdev.konsist.api.Konsist
import com.lemonappdev.konsist.api.declaration.KoFileDeclaration
import com.lemonappdev.konsist.api.verify.assertFalse
import com.lemonappdev.konsist.api.verify.assertTrue
import kotlin.test.Test

/**
 * Rules that keep the architecture clean. They read the source code, so breaking a rule fails CI.
 */
class ArchitectureTest {
    private val production = Konsist.scopeFromProduction()

    private val appFiles: List<KoFileDeclaration> = production.files.filter { file ->
        file.path.endsWith(".kt") &&
            "/build/" !in file.path &&
            "/build-logic/" !in file.path
    }

    private fun KoFileDeclaration.featureName(): String? =
        Regex("/feature/([a-z0-9]+)/").find(path)?.groupValues?.get(1)

    /** Guards the other rules: if the scope were empty they would pass without checking anything. */
    @Test
    fun rulesSeeTheWholeApp() {
        val names = viewModels().map { it.name }.toSet()
        val expected = setOf(
            "TodayViewModel", "SettingsViewModel", "BackupViewModel", "MedicineViewModel", "WaterViewModel",
            "ExpensesViewModel", "ExpenseEditViewModel", "BillsViewModel", "BillEditViewModel",
            "SavingsViewModel", "SavingsGoalViewModel", "SavingsGoalEditViewModel",
            "ReadingViewModel", "BookEditViewModel", "NotesViewModel", "NoteEditViewModel", "ShareViewModel",
            "WorkoutViewModel", "WorkoutLogViewModel", "WorkoutDetailViewModel", "ExerciseEditViewModel",
        )
        kotlin.test.assertTrue(names.containsAll(expected), "ViewModels found: $names")
        listOf("medicine", "water", "expenses", "bills", "reading").forEach { feature ->
            kotlin.test.assertTrue(appFiles.any { "/feature/$feature/api/" in it.path }, "Api files of $feature not found")
        }
        kotlin.test.assertTrue(appFiles.any { "/core/backup/" in it.path }, "Backup files not found")
        kotlin.test.assertTrue(appFiles.any { "/domain/" in it.path }, "Domain files not found")
        kotlin.test.assertTrue(appFiles.any { "/core/designsystem/" in it.path }, "Design system files not found")
        kotlin.test.assertTrue(appFiles.any { "/shared/" in it.path }, "App shell files not found")
    }

    @Test
    fun noMaterialDesign() {
        appFiles.assertFalse(additionalMessage = "Daylo has its own design system. Use core/designsystem, not Material.") { file ->
            file.imports.any { it.name.startsWith("androidx.compose.material") }
        }
    }

    @Test
    fun featuresDoNotKnowEachOther() {
        appFiles.filter { it.featureName() != null }.assertFalse(
            additionalMessage = "A feature may only use another feature's small api module. Navigate through the app shell instead.",
        ) { file ->
            val own = file.featureName()
            file.imports.any { import ->
                import.name.startsWith("app.daylo.feature.") &&
                    !import.name.startsWith("app.daylo.feature.$own.") &&
                    !Regex("^app\\.daylo\\.feature\\.[a-z0-9]+\\.api\\.").containsMatchIn(import.name)
            }
        }
    }

    @Test
    fun featureApiModulesStayThin() {
        appFiles.filter { Regex("/feature/[a-z0-9]+/api/").containsMatchIn(it.path) }.assertFalse(
            additionalMessage = "An api module holds plain types and interfaces only: no UI, no database, no other code.",
        ) { file ->
            file.imports.any { import ->
                import.name.startsWith("androidx.") ||
                    import.name.startsWith("app.daylo.core.database") ||
                    import.name.startsWith("app.daylo.core.ui") ||
                    import.name.startsWith("app.daylo.core.designsystem") ||
                    (import.name.startsWith("app.daylo.feature.") && ".api." !in import.name)
            }
        }
    }

    @Test
    fun domainCodeIsPlainKotlin() {
        appFiles.filter { "/domain/" in it.path }.assertFalse(
            additionalMessage = "Domain code knows no UI, database or phone APIs, so it is easy to test.",
        ) { file ->
            file.imports.any { import ->
                import.name.startsWith("androidx.") ||
                    import.name.startsWith("android.") ||
                    import.name.startsWith("platform.") ||
                    import.name.startsWith("app.daylo.core.database") ||
                    import.name.startsWith("app.daylo.core.ui") ||
                    import.name.startsWith("app.daylo.core.designsystem") ||
                    import.name.startsWith("org.jetbrains.compose")
            }
        }
    }

    @Test
    fun viewModelsDoNotUseTheDatabase() {
        appFiles.filter { file -> file.classes().any { it.name.endsWith("ViewModel") && it.name != "MviViewModel" } }
            .assertFalse(additionalMessage = "ViewModels talk to repositories and use cases, never to Room directly.") { file ->
                file.imports.any { it.name.startsWith("app.daylo.core.database") || it.name.startsWith("androidx.room") }
            }
    }

    @Test
    fun coreDoesNotKnowFeaturesOrTheApp() {
        appFiles.filter { "/core/" in it.path }.assertFalse(additionalMessage = "Core modules sit below features and the app shell.") { file ->
            file.imports.any { it.name.startsWith("app.daylo.feature.") || it.name.startsWith("app.daylo.shared.") }
        }
    }

    @Test
    fun everyViewModelUsesTheMviBase() {
        viewModels().assertTrue(additionalMessage = "Screens use MviViewModel<State, Intent, Effect>.") { viewModel ->
            viewModel.parents().any { it.name.startsWith("MviViewModel") }
        }
    }

    @Test
    fun everyViewModelHasStateIntentAndEffect() {
        val typeNames = (production.classes().map { it.name } + production.interfaces().map { it.name }).toSet()
        viewModels().assertTrue(additionalMessage = "FooViewModel needs FooState, FooIntent and FooEffect (see FooContract.kt).") { viewModel ->
            val prefix = viewModel.name.removeSuffix("ViewModel")
            listOf("State", "Intent", "Effect").all { "$prefix$it" in typeNames }
        }
    }

    @Test
    fun viewModelsDoNotTouchComposeUi() {
        appFiles.filter { file -> file.classes().any { it.name.endsWith("ViewModel") && it.name != "MviViewModel" } }
            .assertFalse(additionalMessage = "ViewModels hold state and logic only; drawing belongs in the screen.") { file ->
                file.imports.any { it.name.startsWith("androidx.compose.ui") || it.name.startsWith("androidx.compose.foundation") }
            }
    }

    @Test
    fun moneyIsNeverAFloatingPointNumber() {
        val moneyName = Regex("(?i)(amount|price|balance|cost|money|total|piasters)")
        val floating = setOf("Double", "Float", "Double?", "Float?")
        production.properties().filter { moneyName.containsMatchIn(it.name) }
            .assertFalse(additionalMessage = "Money is Money (piasters in a Long), never Double or Float.") { property ->
                property.type?.name in floating
            }
        production.functions().flatMap { it.parameters }.filter { moneyName.containsMatchIn(it.name) }
            .assertFalse(additionalMessage = "Money is Money (piasters in a Long), never Double or Float.") { parameter ->
                parameter.type.name in floating
            }
    }

    private fun viewModels() = production.classes()
        .filter { it.name.endsWith("ViewModel") && it.name != "MviViewModel" }
}

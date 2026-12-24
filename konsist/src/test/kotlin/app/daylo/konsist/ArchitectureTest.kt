package app.daylo.konsist

import com.lemonappdev.konsist.api.Konsist
import com.lemonappdev.konsist.api.declaration.KoClassDeclaration
import com.lemonappdev.konsist.api.declaration.KoFileDeclaration
import com.lemonappdev.konsist.api.verify.assertFalse
import com.lemonappdev.konsist.api.verify.assertTrue
import kotlin.test.Test

/**
 * Rules that keep the Clean Architecture boundaries enforceable in CI.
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

    /** Guards the other rules: if the scope were empty or partial they would pass without checking anything. */
    @Test
    fun rulesSeeTheWholeApp() {
        val prefixes = listOf(
            "Today", "Prayer", "PrayerSettings", "Rituals", "Settings", "AiSettings", "Assistant", "Backup",
            "Medicine", "MedicineDetail", "MedicineEdit",
            "Water", "WaterSettings",
            "Expenses", "ExpenseEdit",
            "Bills", "BillEdit",
            "Savings", "SavingsGoal", "SavingsGoalEdit",
            "Reading", "BookEdit",
            "Notes", "NoteEdit", "Share",
            "Workout", "WorkoutLog", "WorkoutDetail", "ExerciseEdit",
        )
        val viewModelNames = viewModels().map { it.name }.toSet()
        val expectedViewModels = prefixes.map { "${it}ViewModel" }.toSet()
        kotlin.test.assertTrue(viewModelNames.containsAll(expectedViewModels), "ViewModels found: $viewModelNames")

        val storeNames = stores().map { it.name }.toSet()
        val expectedStores = prefixes.map { "${it}Store" }.toSet()
        kotlin.test.assertTrue(storeNames.containsAll(expectedStores), "Stores found: $storeNames")

        listOf(
            "today", "prayer", "rituals", "settings", "medicine", "water", "expenses",
            "bills", "savings", "reading", "notes", "workout", "assistant",
        ).forEach { feature ->
            kotlin.test.assertTrue(
                appFiles.any { "/feature/$feature/domain/" in it.path },
                "Domain files of $feature not found",
            )
            kotlin.test.assertTrue(
                appFiles.any { "/feature/$feature/data/" in it.path },
                "Data files of $feature not found",
            )
            kotlin.test.assertTrue(
                appFiles.any { "/feature/$feature/presentation/" in it.path },
                "Presentation files of $feature not found",
            )
        }
        listOf("prayer", "rituals", "medicine", "water", "expenses", "bills", "reading", "notes", "savings", "workout", "assistant").forEach { feature ->
            kotlin.test.assertTrue(appFiles.any { "/feature/$feature/api/" in it.path }, "Api files of $feature not found")
        }
        kotlin.test.assertTrue(appFiles.any { "/core/backup/" in it.path }, "Backup files not found")
        kotlin.test.assertTrue(appFiles.any { "/core/ai/" in it.path }, "AI core files not found")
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
    fun domainCodeIsPureKotlin() {
        appFiles.filter { "/domain/" in it.path }.assertFalse(
            additionalMessage = "Domain code is pure Kotlin: no UI, DI framework, database or platform APIs.",
        ) { file ->
            file.imports.any { import ->
                import.name.startsWith("androidx.") ||
                    import.name.startsWith("android.") ||
                    import.name.startsWith("platform.") ||
                    import.name.startsWith("org.koin.") ||
                    import.name.startsWith("dev.zacsweers.metro") ||
                    import.name.startsWith("app.daylo.core.database") ||
                    import.name.startsWith("app.daylo.core.datastore") ||
                    import.name.startsWith("app.daylo.core.ui") ||
                    import.name.startsWith("app.daylo.core.designsystem") ||
                    import.name.startsWith("app.daylo.core.reminders") ||
                    import.name.startsWith("app.daylo.core.backup") ||
                    import.name.startsWith("app.daylo.core.lock") ||
                    import.name.startsWith("app.daylo.core.ai") ||
                    import.name.startsWith("org.jetbrains.compose")
            }
        }
    }

    @Test
    fun presentationNeverImportsDataOrDatabase() {
        appFiles.filter { "/presentation/" in it.path }.assertFalse(
            additionalMessage = "Presentation depends only on Domain (and optional Reminders interfaces), never Data or Database.",
        ) { file ->
            file.imports.any { import ->
                Regex("^app\\.daylo\\.feature\\.[a-z0-9]+\\.data\\.").containsMatchIn(import.name) ||
                    import.name.startsWith("app.daylo.core.database") ||
                    import.name.startsWith("app.daylo.core.datastore") ||
                    import.name.startsWith("androidx.room") ||
                    import.name.startsWith("app.daylo.core.backup") ||
                    import.name.startsWith("app.daylo.core.lock") ||
                    import.name.startsWith("app.daylo.core.ai")
            }
        }
    }

    @Test
    fun storesArePureUdf() {
        val typeNames = (production.classes().map { it.name } + production.interfaces().map { it.name }).toSet()
        val forbiddenTypes = setOf(
            "NotificationAccess", "BatteryOptimization", "AppLock",
            "BackupService", "BackupFiles", "BackupSettings",
            "AiClient", "AiKeyStorage",
        )
        stores().assertTrue(
            additionalMessage = "FooStore extends BaseUdfStore<FooState, FooIntent, FooEffect>, uses Use Cases, and imports no Lifecycle/Compose/Room/Koin.",
        ) { store ->
            val prefix = store.name.removeSuffix("Store")
            val hasContract = listOf("State", "Intent", "Effect").all { "$prefix$it" in typeNames }
            val extendsBase = store.parents().any { it.name.startsWith("BaseUdfStore") }
            val cleanImports = store.containingFile.imports.none { import ->
                import.name.startsWith("androidx.lifecycle") ||
                    import.name.startsWith("androidx.compose.ui") ||
                    import.name.startsWith("androidx.compose.foundation") ||
                    import.name.startsWith("app.daylo.core.database") ||
                    import.name.startsWith("androidx.room") ||
                    import.name.startsWith("org.koin")
            }
            val cleanParams = store.primaryConstructor?.parameters.orEmpty().none { param ->
                val typeName = param.type.name.removeSuffix("?")
                typeName.endsWith("Repository") ||
                    typeName.endsWith("Gateway") ||
                    typeName.endsWith("Dao") ||
                    typeName in forbiddenTypes
            }
            hasContract && extendsBase && cleanImports && cleanParams
        }
    }

    @Test
    fun viewModelsAreThinLifecycleWrappers() {
        viewModels().assertTrue(
            additionalMessage = "FooViewModel must be a 1-line UdfViewModel wrapper delegating to FooStore.",
        ) { viewModel ->
            val expectedStore = "${viewModel.name.removeSuffix("ViewModel")}Store"
            val extendsUdf = viewModel.parents().any { it.name.startsWith("UdfViewModel") }
            val emptyBody = viewModel.properties().isEmpty() &&
                viewModel.functions().isEmpty() &&
                !viewModel.text.contains("init {")
            val singleStoreParam = viewModel.primaryConstructor?.parameters?.singleOrNull()?.type?.name == expectedStore
            extendsUdf && emptyBody && singleStoreParam
        }
    }

    @Test
    fun noMetroOrKermitLeftBehind() {
        appFiles.assertFalse(additionalMessage = "Metro, MviViewModel and Kermit were removed in favor of Koin and UdfStore.") { file ->
            file.imports.any { import ->
                import.name.startsWith("dev.zacsweers.metro") ||
                    import.name.startsWith("co.touchlab.kermit") ||
                    import.name == "app.daylo.core.ui.MviViewModel"
            }
        }
    }

    @Test
    fun coreDoesNotKnowFeaturesOrTheApp() {
        appFiles.filter { "/core/" in it.path }.assertFalse(additionalMessage = "Core modules sit below features and the app shell.") { file ->
            file.imports.any { it.name.startsWith("app.daylo.feature.") || it.name.startsWith("app.daylo.shared.") }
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

    private fun viewModels(): List<KoClassDeclaration> = production.classes()
        .filter { it.name.endsWith("ViewModel") && it.name != "UdfViewModel" }

    private fun stores(): List<KoClassDeclaration> = production.classes()
        .filter { it.name.endsWith("Store") && it.name != "BaseUdfStore" && it.name != "UdfStore" }
}

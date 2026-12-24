package app.daylo.feature.expenses.data.di

import app.daylo.core.database.seed.DatabaseSeeder
import app.daylo.feature.expenses.api.ExpenseRecorder
import app.daylo.feature.expenses.api.ExpensesAssistantApi
import app.daylo.feature.expenses.api.ExpensesToday
import app.daylo.feature.expenses.data.api.ExpensesAssistantApiImpl
import app.daylo.feature.expenses.data.api.ExpensesTodayProvider
import app.daylo.feature.expenses.data.api.RepositoryExpenseRecorder
import app.daylo.feature.expenses.data.repository.BuiltInCategorySeeder
import app.daylo.feature.expenses.data.repository.DataStoreBudgetRepository
import app.daylo.feature.expenses.data.repository.FileKitReceiptPhotos
import app.daylo.feature.expenses.data.repository.RoomCapturedTransactionRepository
import app.daylo.feature.expenses.data.repository.RoomExpenseRepository
import app.daylo.feature.expenses.domain.repository.BudgetRepository
import app.daylo.feature.expenses.domain.repository.CapturedTransactionRepository
import app.daylo.feature.expenses.domain.repository.ExpenseRepository
import app.daylo.feature.expenses.domain.repository.ReceiptPhotos
import app.daylo.feature.expenses.domain.usecase.AddCategoryUseCase
import app.daylo.feature.expenses.domain.usecase.CheckCaptureAccessUseCase
import app.daylo.feature.expenses.domain.usecase.ConfirmCapturedTransactionUseCase
import app.daylo.feature.expenses.domain.usecase.DeleteExpenseUseCase
import app.daylo.feature.expenses.domain.usecase.DeleteReceiptPhotoUseCase
import app.daylo.feature.expenses.domain.usecase.DismissCapturedTransactionUseCase
import app.daylo.feature.expenses.domain.usecase.GetExpenseUseCase
import app.daylo.feature.expenses.domain.usecase.GetLastExpenseCategoryUseCase
import app.daylo.feature.expenses.domain.usecase.LoadReceiptPhotoUseCase
import app.daylo.feature.expenses.domain.usecase.ObserveBudgetSettingsUseCase
import app.daylo.feature.expenses.domain.usecase.ObserveCategoriesUseCase
import app.daylo.feature.expenses.domain.usecase.ObserveMonthExpensesUseCase
import app.daylo.feature.expenses.domain.usecase.ObservePendingCapturesUseCase
import app.daylo.feature.expenses.domain.usecase.ObserveReceiptScanReadyUseCase
import app.daylo.feature.expenses.domain.usecase.ObserveSafeToSpendUseCase
import app.daylo.feature.expenses.domain.usecase.OpenCaptureSettingsUseCase
import app.daylo.feature.expenses.domain.usecase.SaveBudgetSettingsUseCase
import app.daylo.feature.expenses.domain.usecase.SaveExpenseUseCase
import app.daylo.feature.expenses.domain.usecase.SaveReceiptPhotoUseCase
import app.daylo.feature.expenses.domain.usecase.ScanReceiptUseCase
import app.daylo.feature.expenses.domain.usecase.SetAutoCaptureEnabledUseCase
import app.daylo.feature.expenses.domain.usecase.TakeReceiptPhotoUseCase
import org.koin.core.module.Module
import org.koin.dsl.bind
import org.koin.dsl.module

expect val platformExpensesDataModule: Module

val expensesDataModule = module {
    single { BuiltInCategorySeeder(get()) } bind DatabaseSeeder::class
    single<ReceiptPhotos> { FileKitReceiptPhotos() }
    single<ExpenseRepository> { RoomExpenseRepository(get(), get(), get(), get(), get()) }
    single<BudgetRepository> { DataStoreBudgetRepository(get()) }
    single<CapturedTransactionRepository> { RoomCapturedTransactionRepository(get(), get(), get(), get(), get()) }
    factory<ExpensesToday> { ExpensesTodayProvider(get(), get(), get()) }
    factory<ExpenseRecorder> { RepositoryExpenseRecorder(get()) }
    factory<ExpensesAssistantApi> { ExpensesAssistantApiImpl(get()) }

    factory { ObserveCategoriesUseCase(get()) }
    factory { ObserveMonthExpensesUseCase(get()) }
    factory { GetExpenseUseCase(get()) }
    factory { GetLastExpenseCategoryUseCase(get()) }
    factory { SaveExpenseUseCase(get()) }
    factory { DeleteExpenseUseCase(get()) }
    factory { AddCategoryUseCase(get()) }
    factory { TakeReceiptPhotoUseCase(get()) }
    factory { SaveReceiptPhotoUseCase(get()) }
    factory { LoadReceiptPhotoUseCase(get()) }
    factory { DeleteReceiptPhotoUseCase(get()) }
    factory { ObserveReceiptScanReadyUseCase(get()) }
    factory { ScanReceiptUseCase(get()) }

    factory { ObserveBudgetSettingsUseCase(get()) }
    factory { SaveBudgetSettingsUseCase(get()) }
    factory { SetAutoCaptureEnabledUseCase(get()) }
    factory { ObserveSafeToSpendUseCase(get(), get()) }
    factory { ObservePendingCapturesUseCase(get()) }
    factory { ConfirmCapturedTransactionUseCase(get()) }
    factory { DismissCapturedTransactionUseCase(get()) }
    factory { CheckCaptureAccessUseCase(get()) }
    factory { OpenCaptureSettingsUseCase(get()) }
}

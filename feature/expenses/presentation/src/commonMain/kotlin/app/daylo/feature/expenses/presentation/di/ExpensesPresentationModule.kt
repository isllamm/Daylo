package app.daylo.feature.expenses.presentation.di

import app.daylo.feature.expenses.presentation.ExpenseEditStore
import app.daylo.feature.expenses.presentation.ExpenseEditViewModel
import app.daylo.feature.expenses.presentation.ExpensesStore
import app.daylo.feature.expenses.presentation.ExpensesViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val expensesPresentationModule = module {
    factory {
        ExpensesStore(
            observeMonthExpenses = get(),
            observeCategories = get(),
            observeBudgetSettings = get(),
            saveBudgetSettings = get(),
            setAutoCaptureEnabled = get(),
            observeSafeToSpend = get(),
            observePendingCaptures = get(),
            confirmCaptured = get(),
            dismissCaptured = get(),
            checkCaptureAccess = get(),
            openCaptureSettings = get(),
            clock = get(),
        )
    }
    viewModel { ExpensesViewModel(get()) }

    viewModel { params ->
        ExpenseEditViewModel(
            ExpenseEditStore(
                expenseId = params.getOrNull<Long>(),
                observeCategories = get(),
                getLastCategoryId = get(),
                getExpense = get(),
                saveExpense = get(),
                deleteExpense = get(),
                addCategory = get(),
                takePhoto = get(),
                savePhoto = get(),
                loadPhoto = get(),
                deletePhoto = get(),
                observeReceiptScanReady = get(),
                scanReceipt = get(),
                clock = get(),
            ),
        )
    }
}

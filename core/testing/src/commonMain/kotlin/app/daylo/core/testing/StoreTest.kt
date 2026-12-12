package app.daylo.core.testing

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestResult
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest

/** Runs a pure-Kotlin UDF store test with an unconfined dispatcher (no Dispatchers.Main needed). */
@OptIn(ExperimentalCoroutinesApi::class)
fun runStoreTest(testBody: suspend TestScope.() -> Unit): TestResult =
    runTest(UnconfinedTestDispatcher(), testBody = testBody)

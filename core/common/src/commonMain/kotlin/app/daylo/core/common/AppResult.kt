package app.daylo.core.common

import kotlin.coroutines.cancellation.CancellationException

sealed interface AppResult<out T> {
    data class Ok<out T>(val value: T) : AppResult<T>
    data class Error(val cause: Throwable) : AppResult<Nothing>
}

/** Runs [block] and wraps the outcome. Never swallows coroutine cancellation. */
inline fun <T> appResultOf(block: () -> T): AppResult<T> = try {
    AppResult.Ok(block())
} catch (e: CancellationException) {
    throw e
} catch (e: Throwable) {
    AppResult.Error(e)
}

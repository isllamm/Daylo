package app.daylo.core.common.udf

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Unidirectional Data Flow contract decoupled from AndroidX ViewModel or Compose.
 * - [state]: immutable UI state stream.
 * - [effects]: one-off events (navigation, toasts) delivered once.
 * - [onIntent]: dispatches a user or lifecycle intent into the store.
 */
interface UdfStore<S : Any, I : Any, E : Any> {
    val state: StateFlow<S>
    val effects: Flow<E>
    fun onIntent(intent: I)
}

/**
 * Pure-Kotlin UDF state machine base class.
 * Contains all state observation, intent handling, and side-effect dispatching,
 * bound to a [CoroutineScope] once via [attach] (either by `UdfViewModel` or a unit test).
 */
abstract class BaseUdfStore<S : Any, I : Any, E : Any>(initial: S) : UdfStore<S, I, E> {
    private val _state = MutableStateFlow(initial)
    override val state: StateFlow<S> = _state.asStateFlow()

    private val _effects = Channel<E>(Channel.BUFFERED)
    override val effects: Flow<E> = _effects.receiveAsFlow()

    private var scope: CoroutineScope? = null

    /** Attaches the lifecycle [CoroutineScope] once and starts initial observations. */
    fun attach(scope: CoroutineScope) {
        if (this.scope != null) return
        this.scope = scope
        onStart(scope)
    }

    /** Called once when [attach] binds this store to a scope. */
    protected open fun onStart(scope: CoroutineScope) = Unit

    override fun onIntent(intent: I) {
        val active = checkNotNull(scope) { "UdfStore must be attached to a CoroutineScope before receiving intents." }
        active.launch { handle(intent) }
    }

    protected abstract suspend fun handle(intent: I)

    protected fun reduce(change: S.() -> S) = _state.update(change)

    protected suspend fun send(effect: E) = _effects.send(effect)
}

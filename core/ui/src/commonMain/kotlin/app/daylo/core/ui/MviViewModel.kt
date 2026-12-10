package app.daylo.core.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * The one base class for every screen.
 * - [state]: what the screen draws. Only [reduce] changes it.
 * - [onIntent]: everything the user does comes in here.
 * - [effects]: one-off events (toast, navigate) that must happen exactly once.
 */
abstract class MviViewModel<S : Any, I : Any, E : Any>(initial: S) : ViewModel() {
    private val _state = MutableStateFlow(initial)
    val state: StateFlow<S> = _state.asStateFlow()

    private val _effects = Channel<E>(Channel.BUFFERED)
    val effects: Flow<E> = _effects.receiveAsFlow()

    fun onIntent(intent: I) {
        viewModelScope.launch { handle(intent) }
    }

    protected abstract suspend fun handle(intent: I)

    protected fun reduce(change: S.() -> S) = _state.update(change)

    protected suspend fun send(effect: E) = _effects.send(effect)
}

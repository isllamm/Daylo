package app.daylo.core.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.daylo.core.common.udf.BaseUdfStore
import app.daylo.core.common.udf.UdfStore

/**
 * Thin AndroidX Lifecycle holder that retains a pure-Kotlin [BaseUdfStore] and binds it to [viewModelScope].
 * Contains zero UDF or business logic.
 */
open class UdfViewModel<S : Any, I : Any, E : Any>(
    store: BaseUdfStore<S, I, E>,
) : ViewModel(), UdfStore<S, I, E> by store {
    init {
        store.attach(viewModelScope)
    }
}

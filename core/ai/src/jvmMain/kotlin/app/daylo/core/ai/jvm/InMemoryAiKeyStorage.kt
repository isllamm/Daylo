package app.daylo.core.ai.jvm

import app.daylo.core.ai.AiKeyStorage
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

internal class InMemoryAiKeyStorage : AiKeyStorage {
    private val mutex = Mutex()
    private var key: String? = null

    override suspend fun readKey(): String? = mutex.withLock { key }

    override suspend fun writeKey(key: String) = mutex.withLock {
        this.key = key
    }

    override suspend fun clearKey() = mutex.withLock {
        this.key = null
    }
}

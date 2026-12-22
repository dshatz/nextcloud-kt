package com.dshatz.nextcloud

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.concurrent.Volatile

/** Computes a value on first use and caches it. A failed computation is retried on the next call. */
internal class SuspendLazy<T : Any>(private val initializer: suspend () -> T) {
    private val mutex = Mutex()

    @Volatile
    private var value: T? = null

    suspend fun get(): T = value ?: mutex.withLock { value ?: initializer().also { value = it } }
}

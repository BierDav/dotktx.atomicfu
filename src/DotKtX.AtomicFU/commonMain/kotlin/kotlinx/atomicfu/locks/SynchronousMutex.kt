/*
 * Copyright 2024 JetBrains s.r.o. Use of this source code is governed by the Apache 2.0 license.
 *
 * COMMON fragment: `expect class SynchronousMutex` + the concrete inline `withLock`.
 */

package kotlinx.atomicfu.locks

import kotlin.contracts.ExperimentalContracts
import kotlin.contracts.InvocationKind
import kotlin.contracts.contract

/**
 * Mutual exclusion for Kotlin Multiplatform. Protects a critical section from concurrent access;
 * reentrant on the owning thread. Should not be combined with coroutines/`suspend` (it blocks the
 * waiting thread) — use the coroutines `Mutex` there instead.
 */
public expect class SynchronousMutex() {
    public fun tryLock(): Boolean
    public fun tryLock(timeout: kotlin.time.Duration): Boolean
    public fun lock()
    public fun unlock()
}

/** Executes the given [block] under this mutex's lock. */
@OptIn(ExperimentalContracts::class)
public inline fun <T> SynchronousMutex.withLock(block: () -> T): T {
    contract { callsInPlace(block, InvocationKind.EXACTLY_ONCE) }
    lock()
    return try {
        block()
    } finally {
        unlock()
    }
}

/*
 * Copyright 2017-2024 JetBrains s.r.o. Use of this source code is governed by the Apache 2.0 license.
 *
 * CLR ACTUAL fragment: locks over System.Threading.Monitor (per-thread reentrant). The Monitor calls
 * are wrapped in @PublishedApi-internal, non-inline helpers so the .NET dependency stays sealed in
 * this assembly — the public `inline` entry points inline only a cross-assembly call to these.
 */

package kotlinx.atomicfu.locks

import System.Threading.Monitor

@PublishedApi
internal fun monitorEnter(lock: Any): Unit = Monitor.Enter(lock)

@PublishedApi
internal fun monitorExit(lock: Any): Unit = Monitor.Exit(lock)

@PublishedApi
internal fun monitorTryEnter(lock: Any): Boolean = Monitor.TryEnter(lock)

public actual open class SynchronizedObject actual constructor()

public actual inline fun <T> synchronized(lock: SynchronizedObject, block: () -> T): T {
    monitorEnter(lock)
    try {
        return block()
    } finally {
        monitorExit(lock)
    }
}

public actual class ReentrantLock actual constructor() {
    private val monitor: Any = Any()
    public actual fun lock(): Unit = monitorEnter(monitor)
    public actual fun tryLock(): Boolean = monitorTryEnter(monitor)
    public actual fun unlock(): Unit = monitorExit(monitor)
}

public actual fun reentrantLock(): ReentrantLock = ReentrantLock()

public actual inline fun <T> ReentrantLock.withLock(block: () -> T): T {
    lock()
    try {
        return block()
    } finally {
        unlock()
    }
}

/*
 * Copyright 2024 JetBrains s.r.o. Use of this source code is governed by the Apache 2.0 license.
 *
 * CLR ACTUAL fragment: SynchronousMutex wraps the ported NativeMutex (like the Kotlin/Native actual).
 */

package kotlinx.atomicfu.locks

import kotlin.time.Duration

@OptIn(ExperimentalThreadBlockingApi::class)
public actual class SynchronousMutex actual constructor() {
    private val lock = NativeMutex()
    public actual fun tryLock(): Boolean = lock.tryLock()
    public actual fun tryLock(timeout: Duration): Boolean = lock.tryLock(timeout)
    public actual fun lock(): Unit = lock.lock()
    public actual fun unlock(): Unit = lock.unlock()
}

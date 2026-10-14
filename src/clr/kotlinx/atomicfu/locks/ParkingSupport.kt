/*
 * Copyright 2024 JetBrains s.r.o. Use of this source code is governed by the Apache 2.0 license.
 *
 * CLR ACTUAL fragment: parking over per-thread System.Threading.SemaphoreSlim(0,1). Its single
 * binary permit reproduces LockSupport's park/unpark contract (an unpark BEFORE a park is remembered;
 * a second Release throws — the CurrentCount guard keeps that within contract). ThreadLocal<Any>
 * (concrete `object`) avoids a user-type external-generic instantiation; the handle is cast on read.
 */

package kotlinx.atomicfu.locks

import kotlin.time.Duration
import kotlin.time.DurationUnit
import kotlin.time.TimeMark
import System.Threading.SemaphoreSlim
import System.Threading.ThreadLocal

@ExperimentalThreadBlockingApi
public actual class ParkingHandle internal constructor() {
    internal val sem: SemaphoreSlim = SemaphoreSlim(0, 1)
}

@ExperimentalThreadBlockingApi
public actual object ParkingSupport {
    private val handles: ThreadLocal<Any> = ThreadLocal<Any>()

    public actual fun park(timeout: Duration) {
        val handle = currentThreadHandle()
        if (timeout == Duration.INFINITE) {
            handle.sem.Wait()
        } else {
            handle.sem.Wait(toMillis(timeout))
        }
    }

    public actual fun parkUntil(deadline: TimeMark): Unit = park(deadline.elapsedNow() * -1)

    public actual fun unpark(handle: ParkingHandle) {
        // Guard so a redundant unpark (permit already granted) does not overflow the semaphore.
        if (handle.sem.CurrentCount == 0) {
            handle.sem.Release()
        }
    }

    public actual fun currentThreadHandle(): ParkingHandle {
        // IsValueCreated (not a null check): kotc types ThreadLocal<Any>.Value as non-null.
        if (!handles.IsValueCreated) {
            handles.Value = ParkingHandle()
        }
        return handles.Value as ParkingHandle
    }

    private fun toMillis(timeout: Duration): Int {
        val millis = timeout.toLong(DurationUnit.MILLISECONDS)
        return when {
            millis <= 0L -> 0
            millis > Int.MAX_VALUE.toLong() -> Int.MAX_VALUE
            else -> millis.toInt()
        }
    }
}

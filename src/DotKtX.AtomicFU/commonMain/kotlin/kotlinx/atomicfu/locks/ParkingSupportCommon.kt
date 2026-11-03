/*
 * Copyright 2024 JetBrains s.r.o. Use of this source code is governed by the Apache 2.0 license.
 *
 * COMMON fragment: the `expect` parking API + the experimental-marker annotation. CLR actuals use
 * per-thread System.Threading.SemaphoreSlim.
 */

package kotlinx.atomicfu.locks

import kotlin.time.Duration
import kotlin.time.TimeMark

/**
 * Marks [ParkingHandle] and [ParkingSupport] as experimental low-level API.
 */
@Retention(AnnotationRetention.BINARY)
@Target(
    AnnotationTarget.CLASS,
    AnnotationTarget.FUNCTION,
    AnnotationTarget.PROPERTY,
    AnnotationTarget.TYPEALIAS,
)
@RequiresOptIn(
    level = RequiresOptIn.Level.ERROR,
    message = "This API is experimental. It is low-level and might change in the future."
)
public annotation class ExperimentalThreadBlockingApi

/**
 * Parking/unparking support for threads — a building block for locks and other synchronization
 * primitives. A [park]/[parkUntil] call pauses the current thread; it resumes on [unpark], on
 * timeout/deadline, or on a spurious wakeup. The caller must re-check its own condition on wakeup.
 */
@ExperimentalThreadBlockingApi
public expect object ParkingSupport {
    public fun park(timeout: Duration)
    public fun parkUntil(deadline: TimeMark)
    public fun unpark(handle: ParkingHandle)
    public fun currentThreadHandle(): ParkingHandle
}

/** A handle allowing to unpark a thread of execution via [ParkingSupport.unpark]. One per thread. */
@ExperimentalThreadBlockingApi
public expect class ParkingHandle

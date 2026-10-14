/*
 * Copyright 2016-2020 JetBrains s.r.o. Use of this source code is governed by the Apache 2.0 license.
 *
 * COMMON fragment: the `expect` trace factories + the concrete TraceBase. CLR actuals are no-ops.
 */

package kotlinx.atomicfu

/** Creates a `Trace` object for tracing atomic operations. (CLR: no-op.) */
@Suppress("FunctionName")
public expect fun Trace(size: Int = 32, format: TraceFormat = traceFormatDefault): TraceBase

/** Adds a name to the trace. (CLR: no-op.) */
public expect fun TraceBase.named(name: String): TraceBase

/** The default trace string formatter. */
public expect val traceFormatDefault: TraceFormat

/** Base class for implementations of `Trace`. */
public open class TraceBase internal constructor() {
    public open fun append(event: Any) {}
    public open fun append(event1: Any, event2: Any) {}
    public open fun append(event1: Any, event2: Any, event3: Any) {}
    public open fun append(event1: Any, event2: Any, event3: Any, event4: Any) {}

    public inline operator fun invoke(event: () -> Any) {
        append(event())
    }

    /** NOP tracing. */
    public object None : TraceBase()
}

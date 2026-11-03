/*
 * Copyright 2016-2020 JetBrains s.r.o. Use of this source code is governed by the Apache 2.0 license.
 *
 * COMMON fragment: TraceFormat is fully platform-agnostic.
 */

package kotlinx.atomicfu

/** Trace string formatter. */
public open class TraceFormat {
    public open fun format(index: Int, event: Any): String = "$index: $event"
}

/** Creates a trace string formatter with the given [format] code block. */
public inline fun TraceFormat(crossinline format: (index: Int, event: Any) -> String): TraceFormat =
    object : TraceFormat() {
        override fun format(index: Int, event: Any): String = format(index, event)
    }

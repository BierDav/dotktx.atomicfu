/*
 * Copyright 2017-2018 JetBrains s.r.o. Use of this source code is governed by the Apache 2.0 license.
 *
 * COMMON fragment of the CLR atomicfu port: the platform-agnostic public API — `expect` atomic
 * classes + `expect` factories, plus the concrete inline RMW helpers and (deprecated) atomic arrays.
 * The CLR `actual`s live in ../../../clr/kotlinx/atomicfu/AtomicFU.kt.
 */

package kotlinx.atomicfu

import kotlinx.atomicfu.TraceBase.None
import kotlin.reflect.KProperty

// ==================================== Factory functions ====================================

/** Creates atomic reference with a given [initial] value and a [trace] object. */
public expect fun <T> atomic(initial: T, trace: TraceBase = None): AtomicRef<T>

/** Creates atomic reference with a given [initial] value. */
public expect fun <T> atomic(initial: T): AtomicRef<T>

/** Creates atomic [Int] with a given [initial] value and a [trace] object. */
public expect fun atomic(initial: Int, trace: TraceBase = None): AtomicInt

/** Creates atomic [Int] with a given [initial] value. */
public expect fun atomic(initial: Int): AtomicInt

/** Creates atomic [Long] with a given [initial] value and a [trace] object. */
public expect fun atomic(initial: Long, trace: TraceBase = None): AtomicLong

/** Creates atomic [Long] with a given [initial] value. */
public expect fun atomic(initial: Long): AtomicLong

/** Creates atomic [Boolean] with a given [initial] value and a [trace] object. */
public expect fun atomic(initial: Boolean, trace: TraceBase = None): AtomicBoolean

/** Creates atomic [Boolean] with a given [initial] value. */
public expect fun atomic(initial: Boolean): AtomicBoolean

/** Creates array of AtomicRef<T> of specified size, where each element is initialised with null value. */
@Suppress("DEPRECATION")
public fun <T> atomicArrayOfNulls(size: Int): AtomicArray<T?> = AtomicArray(size)

// ==================================== AtomicRef ====================================

/**
 * Atomic reference to a variable of type [T] with volatile reads/writes via [value] and atomic
 * read-modify-write operations like [compareAndSet].
 */
public expect class AtomicRef<T> {
    public var value: T
    public operator fun getValue(thisRef: Any?, property: KProperty<*>): T
    public operator fun setValue(thisRef: Any?, property: KProperty<*>, value: T)
    public fun lazySet(value: T)
    public fun compareAndSet(expect: T, update: T): Boolean
    public fun getAndSet(value: T): T
}

public inline fun <T> AtomicRef<T>.loop(action: (T) -> Unit): Nothing {
    while (true) { action(value) }
}

public inline fun <T> AtomicRef<T>.update(function: (T) -> T) {
    while (true) {
        val cur = value
        val upd = function(cur)
        if (compareAndSet(cur, upd)) return
    }
}

public inline fun <T> AtomicRef<T>.getAndUpdate(function: (T) -> T): T {
    while (true) {
        val cur = value
        val upd = function(cur)
        if (compareAndSet(cur, upd)) return cur
    }
}

public inline fun <T> AtomicRef<T>.updateAndGet(function: (T) -> T): T {
    while (true) {
        val cur = value
        val upd = function(cur)
        if (compareAndSet(cur, upd)) return upd
    }
}

// ==================================== AtomicBoolean ====================================

/** Atomic reference to a [Boolean] variable. */
public expect class AtomicBoolean {
    public var value: Boolean
    public operator fun getValue(thisRef: Any?, property: KProperty<*>): Boolean
    public operator fun setValue(thisRef: Any?, property: KProperty<*>, value: Boolean)
    public fun lazySet(value: Boolean)
    public fun compareAndSet(expect: Boolean, update: Boolean): Boolean
    public fun getAndSet(value: Boolean): Boolean
}

public inline fun AtomicBoolean.loop(action: (Boolean) -> Unit): Nothing {
    while (true) { action(value) }
}

public inline fun AtomicBoolean.update(function: (Boolean) -> Boolean) {
    while (true) {
        val cur = value
        val upd = function(cur)
        if (compareAndSet(cur, upd)) return
    }
}

public inline fun AtomicBoolean.getAndUpdate(function: (Boolean) -> Boolean): Boolean {
    while (true) {
        val cur = value
        val upd = function(cur)
        if (compareAndSet(cur, upd)) return cur
    }
}

public inline fun AtomicBoolean.updateAndGet(function: (Boolean) -> Boolean): Boolean {
    while (true) {
        val cur = value
        val upd = function(cur)
        if (compareAndSet(cur, upd)) return upd
    }
}

// ==================================== AtomicInt ====================================

/** Atomic reference to an [Int] variable. */
public expect class AtomicInt {
    public var value: Int
    public operator fun getValue(thisRef: Any?, property: KProperty<*>): Int
    public operator fun setValue(thisRef: Any?, property: KProperty<*>, value: Int)
    public fun lazySet(value: Int)
    public fun compareAndSet(expect: Int, update: Int): Boolean
    public fun getAndSet(value: Int): Int
    public fun getAndIncrement(): Int
    public fun getAndDecrement(): Int
    public fun getAndAdd(delta: Int): Int
    public fun addAndGet(delta: Int): Int
    public fun incrementAndGet(): Int
    public fun decrementAndGet(): Int
    public operator fun plusAssign(delta: Int)
    public operator fun minusAssign(delta: Int)
}

public inline fun AtomicInt.loop(action: (Int) -> Unit): Nothing {
    while (true) { action(value) }
}

public inline fun AtomicInt.update(function: (Int) -> Int) {
    while (true) {
        val cur = value
        val upd = function(cur)
        if (compareAndSet(cur, upd)) return
    }
}

public inline fun AtomicInt.getAndUpdate(function: (Int) -> Int): Int {
    while (true) {
        val cur = value
        val upd = function(cur)
        if (compareAndSet(cur, upd)) return cur
    }
}

public inline fun AtomicInt.updateAndGet(function: (Int) -> Int): Int {
    while (true) {
        val cur = value
        val upd = function(cur)
        if (compareAndSet(cur, upd)) return upd
    }
}

// ==================================== AtomicLong ====================================

/** Atomic reference to a [Long] variable. */
public expect class AtomicLong {
    public var value: Long
    public operator fun getValue(thisRef: Any?, property: KProperty<*>): Long
    public operator fun setValue(thisRef: Any?, property: KProperty<*>, value: Long)
    public fun lazySet(value: Long)
    public fun compareAndSet(expect: Long, update: Long): Boolean
    public fun getAndSet(value: Long): Long
    public fun getAndIncrement(): Long
    public fun getAndDecrement(): Long
    public fun getAndAdd(delta: Long): Long
    public fun addAndGet(delta: Long): Long
    public fun incrementAndGet(): Long
    public fun decrementAndGet(): Long
    public operator fun plusAssign(delta: Long)
    public operator fun minusAssign(delta: Long)
}

public inline fun AtomicLong.loop(action: (Long) -> Unit): Nothing {
    while (true) { action(value) }
}

public inline fun AtomicLong.update(function: (Long) -> Long) {
    while (true) {
        val cur = value
        val upd = function(cur)
        if (compareAndSet(cur, upd)) return
    }
}

public inline fun AtomicLong.getAndUpdate(function: (Long) -> Long): Long {
    while (true) {
        val cur = value
        val upd = function(cur)
        if (compareAndSet(cur, upd)) return cur
    }
}

public inline fun AtomicLong.updateAndGet(function: (Long) -> Long): Long {
    while (true) {
        val cur = value
        val upd = function(cur)
        if (compareAndSet(cur, upd)) return upd
    }
}

// ==================================== Atomic arrays (deprecated, common) ====================================

/** Creates a new array of AtomicInt values of the specified size, each initialised with 0. */
@Deprecated(
    message = "Atomic array types provided by the kotlinx-atomicfu are prone to various bugs and will be removed soon. " +
            "Use AtomicIntArray type provided by the Kotlin standard library instead.",
    level = DeprecationLevel.WARNING,
    replaceWith = ReplaceWith("kotlin.concurrent.atomics.AtomicIntArray(size)")
)
@Suppress("DEPRECATION")
public class AtomicIntArray(size: Int) {
    private val array = Array(size) { atomic(0) }
    public val size: Int get() = array.size
    public operator fun get(index: Int): AtomicInt = array[index]
}

/** Creates a new array of AtomicLong values of the specified size, each initialised with 0L. */
@Deprecated(
    message = "Atomic array types provided by the kotlinx-atomicfu are prone to various bugs and will be removed soon. " +
            "Use AtomicLongArray type provided by the Kotlin standard library instead.",
    level = DeprecationLevel.WARNING,
    replaceWith = ReplaceWith("kotlin.concurrent.atomics.AtomicLongArray(size)")
)
@Suppress("DEPRECATION")
public class AtomicLongArray(size: Int) {
    private val array = Array(size) { atomic(0L) }
    public val size: Int get() = array.size
    public operator fun get(index: Int): AtomicLong = array[index]
}

/** Creates a new array of AtomicBoolean values of the specified size, each initialised with false. */
@Deprecated(
    message = "Atomic array types provided by the kotlinx-atomicfu are prone to various bugs and will be removed soon. " +
            "There is no direct replacement for this type in the standard library. " +
            "Consider encoding boolean values as Int constants and using kotlin.concurrent.atomics.AtomicIntArray instead.",
    level = DeprecationLevel.WARNING
)
@Suppress("DEPRECATION")
public class AtomicBooleanArray(size: Int) {
    private val array = Array(size) { atomic(false) }
    public val size: Int get() = array.size
    public operator fun get(index: Int): AtomicBoolean = array[index]
}

@Deprecated(
    message = "Atomic array types provided by the kotlinx-atomicfu are prone to various bugs and will be removed soon. " +
            "Use AtomicArray type provided by the Kotlin standard library instead.",
    level = DeprecationLevel.WARNING,
    replaceWith = ReplaceWith("kotlin.concurrent.atomics.AtomicArray<T>")
)
@Suppress("DEPRECATION")
public class AtomicArray<T> internal constructor(size: Int) {
    private val array = Array(size) { atomic<T?>(null) }
    public val size: Int get() = array.size
    public operator fun get(index: Int): AtomicRef<T?> = array[index]
}

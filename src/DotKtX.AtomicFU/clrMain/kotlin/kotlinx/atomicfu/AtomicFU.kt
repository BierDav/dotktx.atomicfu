/*
 * Copyright 2017-2018 JetBrains s.r.o. Use of this source code is governed by the Apache 2.0 license.
 *
 * CLR ACTUAL fragment: the atomic wrapper classes + factories. Each delegates to the stdlib's
 * kotlin.concurrent.atomics.* (Interlocked-backed for Int/Long, Monitor for Boolean/Reference).
 */

@file:OptIn(ExperimentalAtomicApi::class)

package kotlinx.atomicfu

import kotlin.concurrent.atomics.AtomicInt as KAtomicInt
import kotlin.concurrent.atomics.AtomicLong as KAtomicLong
import kotlin.concurrent.atomics.AtomicBoolean as KAtomicBoolean
import kotlin.concurrent.atomics.AtomicReference as KAtomicRef
import kotlin.concurrent.atomics.ExperimentalAtomicApi
import kotlin.reflect.KProperty
import kotlinx.atomicfu.TraceBase.None

// ==================================== Factories ====================================

public actual fun <T> atomic(initial: T, trace: TraceBase): AtomicRef<T> = AtomicRef<T>(KAtomicRef<T>(initial))
public actual fun <T> atomic(initial: T): AtomicRef<T> = atomic(initial, None)
public actual fun atomic(initial: Int, trace: TraceBase): AtomicInt = AtomicInt(KAtomicInt(initial))
public actual fun atomic(initial: Int): AtomicInt = atomic(initial, None)
public actual fun atomic(initial: Long, trace: TraceBase): AtomicLong = AtomicLong(KAtomicLong(initial))
public actual fun atomic(initial: Long): AtomicLong = atomic(initial, None)
public actual fun atomic(initial: Boolean, trace: TraceBase): AtomicBoolean = AtomicBoolean(KAtomicBoolean(initial))
public actual fun atomic(initial: Boolean): AtomicBoolean = atomic(initial, None)

// ==================================== AtomicRef ====================================

// Backed directly by kotlin.concurrent.atomics.AtomicReference<T> (identity CAS). The earlier
// AtomicReference<Any?> erasure workaround is no longer needed — the toolchain now constructs an
// external generic over a free type parameter (kotlin/clr #123 fix).
public actual class AtomicRef<T> internal constructor(@PublishedApi internal val a: KAtomicRef<T>) {
    public actual var value: T
        get() = a.load()
        set(value) { a.store(value) }

    public actual operator fun getValue(thisRef: Any?, property: KProperty<*>): T = value
    public actual operator fun setValue(thisRef: Any?, property: KProperty<*>, value: T) { this.value = value }

    public actual fun lazySet(value: T) { a.store(value) }
    public actual fun compareAndSet(expect: T, update: T): Boolean = a.compareAndSet(expect, update)
    public actual fun getAndSet(value: T): T = a.exchange(value)

    override fun toString(): String = value.toString()
}

// ==================================== AtomicBoolean ====================================

public actual class AtomicBoolean internal constructor(@PublishedApi internal val a: KAtomicBoolean) {
    public actual var value: Boolean
        get() = a.load()
        set(value) { a.store(value) }

    public actual operator fun getValue(thisRef: Any?, property: KProperty<*>): Boolean = value
    public actual operator fun setValue(thisRef: Any?, property: KProperty<*>, value: Boolean) { this.value = value }

    public actual fun lazySet(value: Boolean) { a.store(value) }
    public actual fun compareAndSet(expect: Boolean, update: Boolean): Boolean = a.compareAndSet(expect, update)
    public actual fun getAndSet(value: Boolean): Boolean = a.exchange(value)

    override fun toString(): String = value.toString()
}

// ==================================== AtomicInt ====================================

public actual class AtomicInt internal constructor(@PublishedApi internal val a: KAtomicInt) {
    public actual var value: Int
        get() = a.load()
        set(value) { a.store(value) }

    public actual operator fun getValue(thisRef: Any?, property: KProperty<*>): Int = value
    public actual operator fun setValue(thisRef: Any?, property: KProperty<*>, value: Int) { this.value = value }

    public actual fun lazySet(value: Int) { a.store(value) }
    public actual fun compareAndSet(expect: Int, update: Int): Boolean = a.compareAndSet(expect, update)
    public actual fun getAndSet(value: Int): Int = a.exchange(value)

    // fetchAndAdd returns the OLD value, addAndFetch the NEW — a direct match.
    public actual fun getAndIncrement(): Int = a.fetchAndAdd(1)
    public actual fun getAndDecrement(): Int = a.fetchAndAdd(-1)
    public actual fun getAndAdd(delta: Int): Int = a.fetchAndAdd(delta)
    public actual fun addAndGet(delta: Int): Int = a.addAndFetch(delta)
    public actual fun incrementAndGet(): Int = a.addAndFetch(1)
    public actual fun decrementAndGet(): Int = a.addAndFetch(-1)

    public actual operator fun plusAssign(delta: Int) { getAndAdd(delta) }
    public actual operator fun minusAssign(delta: Int) { getAndAdd(-delta) }

    override fun toString(): String = value.toString()
}

// ==================================== AtomicLong ====================================

public actual class AtomicLong internal constructor(@PublishedApi internal val a: KAtomicLong) {
    public actual var value: Long
        get() = a.load()
        set(value) { a.store(value) }

    public actual operator fun getValue(thisRef: Any?, property: KProperty<*>): Long = value
    public actual operator fun setValue(thisRef: Any?, property: KProperty<*>, value: Long) { this.value = value }

    public actual fun lazySet(value: Long) { a.store(value) }
    public actual fun compareAndSet(expect: Long, update: Long): Boolean = a.compareAndSet(expect, update)
    public actual fun getAndSet(value: Long): Long = a.exchange(value)

    public actual fun getAndIncrement(): Long = a.fetchAndAdd(1L)
    public actual fun getAndDecrement(): Long = a.fetchAndAdd(-1L)
    public actual fun getAndAdd(delta: Long): Long = a.fetchAndAdd(delta)
    public actual fun addAndGet(delta: Long): Long = a.addAndFetch(delta)
    public actual fun incrementAndGet(): Long = a.addAndFetch(1L)
    public actual fun decrementAndGet(): Long = a.addAndFetch(-1L)

    public actual operator fun plusAssign(delta: Long) { getAndAdd(delta) }
    public actual operator fun minusAssign(delta: Long) { getAndAdd(-delta) }

    override fun toString(): String = value.toString()
}

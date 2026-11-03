// Cross-module end-to-end consumer of DotKtX.AtomicFU.dll (referenced as a real .NET/Kotlin
// assembly). Drives the full public API through the round-trip (Kotlin-consuming-Kotlin) path:
// instance calls that dispatch virtually, direct property get/set, the inline extension helpers
// update/getAndUpdate/withLock, generic factories (atomic<T?>, atomicArrayOfNulls<T>), and the
// Monitor-backed locks. Single-threaded → deterministic; asserted by ../../scripts/verify.sh.

import kotlinx.atomicfu.atomic
import kotlinx.atomicfu.atomicArrayOfNulls
import kotlinx.atomicfu.update
import kotlinx.atomicfu.getAndUpdate
import kotlinx.atomicfu.locks.SynchronizedObject
import kotlinx.atomicfu.locks.synchronized
import kotlinx.atomicfu.locks.reentrantLock
import kotlinx.atomicfu.locks.withLock

fun main() {
    // AtomicInt: arithmetic RMW + inline extension helpers + direct property read/write.
    val n = atomic(0)
    repeat(5) { n.incrementAndGet() }
    println(n.value)                         // 5
    n.update { it + 10 }
    println(n.value)                         // 15
    println(n.getAndUpdate { it * 2 })       // 15 (old; now 30)
    n.value = 100                            // direct property SET
    println(n.value)                         // 100

    // AtomicLong.
    val l = atomic(1000L)
    println(l.addAndGet(1L))                 // 1001

    // AtomicBoolean.
    val b = atomic(false)
    println(b.compareAndSet(false, true))    // true

    // AtomicRef identity CAS + update (generic factory atomic<T?>).
    val ref = atomic<String?>(null)
    println(ref.compareAndSet(null, "hi"))   // true
    ref.update { it + "!" }
    println(ref.value)                       // hi!

    // Generic atomic array (generic factory + members must survive re-import).
    @Suppress("DEPRECATION")
    val arr = atomicArrayOfNulls<String>(3)
    arr[1].value = "x"
    println(arr.size)                        // 3
    println(arr[1].value)                    // x

    // Monitor-backed locks: non-extension inline `synchronized` + inline EXTENSION `withLock`.
    val lock = SynchronizedObject()
    println(synchronized(lock) { n.value + 1 })   // 101
    val rl = reentrantLock()
    println(rl.withLock { "locked" })             // locked
}

import kotlinx.atomicfu.atomic
import kotlinx.atomicfu.update
import kotlinx.atomicfu.locks.SynchronizedObject
import kotlinx.atomicfu.locks.synchronized
import kotlinx.atomicfu.locks.reentrantLock
import kotlinx.atomicfu.locks.withLock

fun main() {
    val n = atomic(0)
    repeat(5) { n.incrementAndGet() }
    println(n.value)                         // 5
    println(n.getAndAdd(10))                 // 5
    println(n.value)                         // 15
    println(n.compareAndSet(15, 42))         // true

    val l = atomic(1000L)
    println(l.addAndGet(1L))                 // 1001

    val b = atomic(false)
    println(b.compareAndSet(false, true))    // true

    val ref = atomic<String?>(null)
    println(ref.compareAndSet(null, "hi"))   // true
    ref.update { it + "!" }
    println(ref.value)                       // hi!

    val lock = SynchronizedObject()
    println(synchronized(lock) { n.value + 1 })   // 43

    val rl = reentrantLock()
    println(rl.withLock { "locked" })             // locked
}

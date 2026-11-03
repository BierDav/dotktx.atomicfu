import kotlinx.atomicfu.atomic
import kotlinx.atomicfu.locks.ParkingSupport
import kotlinx.atomicfu.locks.SynchronousMutex
import kotlinx.atomicfu.locks.withLock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import System.Threading.Thread
import System.Threading.ThreadStart

fun main() {
    // 1) park with a finite timeout must RETURN (not hang) -> proves SemaphoreSlim timed Wait.
    ParkingSupport.park(50.milliseconds)
    println("timeout-return")

    // 2) pre-unpark: unpark self, then an INFINITE park returns immediately (remembered permit).
    val h = ParkingSupport.currentThreadHandle()
    ParkingSupport.unpark(h)
    ParkingSupport.park(Duration.INFINITE)
    println("preunpark-ok")

    // 3) SynchronousMutex is reentrant on the owning thread (NativeMutex over ParkingSupport).
    val m = SynchronousMutex()
    val r = m.withLock { m.withLock { 7 } }
    println("reentrant=$r")

    // 4) genuine cross-thread unpark: worker sets flag + unparks the parked main thread.
    val mainH = ParkingSupport.currentThreadHandle()
    val done = atomic(false)
    val t = Thread(ThreadStart {
        Thread.Sleep(50)
        done.value = true
        ParkingSupport.unpark(mainH)
    })
    t.Start()
    while (!done.value) ParkingSupport.park(Duration.INFINITE)
    println("crossthread-ok")
}

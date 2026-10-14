/*
 * Copyright 2024 JetBrains s.r.o. Use of this source code is governed by the Apache 2.0 license.
 *
 * Ported verbatim from atomicfu's concurrentMain source set. It is target-agnostic: it depends only
 * on the ported atomics and the public [ParkingSupport] (park/unpark/currentThreadHandle), so it
 * compiles unchanged on the CLR and backs [SynchronousMutex] with a fair, reentrant lock.
 */

@file:OptIn(ExperimentalThreadBlockingApi::class)

package kotlinx.atomicfu.locks

import kotlinx.atomicfu.AtomicRef
import kotlinx.atomicfu.atomic
import kotlin.time.Duration
import kotlin.time.TimeSource

/**
 * Fair, reentrant mutex built on [ParkingSupport] and a Michael-Scott parking queue.
 * [park] and [unpark] functions can be passed for testability.
 */
internal class NativeMutex(
    val park: (Duration) -> Unit = { ParkingSupport.park(it) },
    val unpark: (ParkingHandle) -> Unit = { ParkingSupport.unpark(it) },
) {
    /**
     * The [state] variable stands for: 0 -> Lock is free
     *                                  1 -> Lock is locked but no waiters
     *                                  4 -> Lock is locked with 3 waiters
     *
     * The state.incrementAndGet() call makes my claim on the lock.
     * The returned value either means I acquired it (when it is 1).
     * Or I need to enqueue and park (when it is > 1).
     *
     * The [holdCount] variable is to enable reentrancy.
     */
    private val parkingQueue = ParkingQueue()
    private val owningThread = atomic<ParkingHandle?>(null)
    private val state = atomic(0)
    private val holdCount = atomic(0)

    fun lock() {
        tryLock(Duration.INFINITE)
    }

    fun tryLock(duration: Duration): Boolean {
        val currentParkingHandle = ParkingSupport.currentThreadHandle()

        // Has to be checked in this order!
        if (holdCount.value > 0 && currentParkingHandle == owningThread.value) {
            // Is reentring thread
            holdCount.incrementAndGet()
            return true
        }

        // Otherwise try acquire lock
        val newState = this@NativeMutex.state.incrementAndGet()
        check(newState > 0) { "Negative mutex state should not be possible" }

        // If new state 1 than I have acquired lock skipping queue.
        if (newState == 1) {
            owningThread.value = currentParkingHandle
            holdCount.incrementAndGet()
            return true
        }

        // If state larger than 1 -> enqueue and park
        val prevNode = parkingQueue.enqueue()
        // if timeout
        if (!prevNode.nodeWait(duration)) return false
        parkingQueue.dequeue()
        owningThread.value = currentParkingHandle
        holdCount.incrementAndGet()
        return true
    }

    fun unlock() {
        val currentThreadId = ParkingSupport.currentThreadHandle()
        val currentOwnerId = owningThread.value
        check(currentThreadId == currentOwnerId) { "Thread is not holding the lock" }

        // dec hold count
        check(holdCount.value > 0) { "Thread unlocked more than it locked" }
        val newHoldCount = holdCount.decrementAndGet()
        if (newHoldCount > 0) return

        // Lock is released by decrementing (only if decremented to 0)
        val currentState = this@NativeMutex.state.decrementAndGet()
        if (currentState == 0) return

        check(currentState > 0) { "Negative mutex state should not be possible" }
        // If waiters wake up the first in line. The woken up thread will dequeue the node.
        var nextParker = parkingQueue.getHead()
        // If cancelled and dequeue and try next
        while (!nextParker.nodeWake()) {
            parkingQueue.dequeue()
            nextParker = parkingQueue.getHead()

            // If no nodes left leave mutex in unlocked state
            if (this@NativeMutex.state.decrementAndGet() == 0) return
        }
    }

    fun tryLock(): Boolean {
        val currentThreadId = ParkingSupport.currentThreadHandle()
        if (holdCount.value > 0 && owningThread.value == currentThreadId || this@NativeMutex.state.compareAndSet(0, 1)) {
            owningThread.value = currentThreadId
            holdCount.incrementAndGet()
            return true
        }
        return false
    }

    // Based on Micheal-Scott Queue
    inner class ParkingQueue {
        private val head: AtomicRef<Node>
        private val tail: AtomicRef<Node>

        init {
            val first = Node()
            head = atomic(first)
            tail = atomic(first)
        }

        fun getHead(): Node {
            return head.value
        }

        fun enqueue(): Node {
            while (true) {
                val node = Node()
                val curTail = tail.value
                if (curTail.next.compareAndSet(null, node)) {
                    tail.compareAndSet(curTail, node)
                    return curTail
                } else tail.compareAndSet(curTail, curTail.next.value!!)
            }
        }

        fun dequeue() {
            while (true) {
                val currentHead = head.value
                val currentHeadNext = currentHead.next.value ?: throw IllegalStateException("Dequeing parker but already empty, should not be possible")
                if (head.compareAndSet(currentHead, currentHeadNext)) return
            }
        }
    }

    /**
     * A [Node] is one spot in the mutex's queue. It has a reference to the [next] node in the queue.
     */
    inner class Node {
        val state = atomic<Any>(Empty)
        val next = atomic<Node?>(null)

        fun nodeWait(duration: Duration): Boolean {
            val deadline = TimeSource.Monotonic.markNow() + duration
            while (true) {
                when (state.value) {
                    Empty -> if (state.compareAndSet(Empty, ParkingSupport.currentThreadHandle())) {
                        park(deadline - TimeSource.Monotonic.markNow())
                        if (deadline < TimeSource.Monotonic.markNow())
                            state.compareAndSet(ParkingSupport.currentThreadHandle(), TimedOut)
                    }
                    is ParkingHandle -> {
                        park(deadline - TimeSource.Monotonic.markNow())
                        if (deadline < TimeSource.Monotonic.markNow())
                            state.compareAndSet(ParkingSupport.currentThreadHandle(), TimedOut)
                    }
                    Awoken -> return true
                    TimedOut -> return false
                }
            }
        }

        fun nodeWake(): Boolean {
            while (true) {
                when (val currentState = state.value) {
                    Empty -> if (state.compareAndSet(Empty, Awoken)) return true
                    is ParkingHandle -> if (state.compareAndSet(currentState, Awoken)) {
                        unpark(currentState)
                        return true
                    }
                    Awoken -> throw IllegalStateException("Node is already woken")
                    TimedOut -> return false
                }
            }
        }
    }

    private object Empty
    private object Awoken
    private object TimedOut

    /**
     * For testing purposes only, not thread safe!
     */
    internal fun getQueueSize(): Int {
        var size = 0
        var node: Node? = parkingQueue.getHead()
        while (node != null) {
            node = node.next.value
            size++
        }
        return size
    }
}

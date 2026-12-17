package com.undertaleai.performance

import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.atomic.AtomicInteger

/**
 * Pool de objetos genérico thread-safe para reducir presión de GC.
 * Usado para TrackedObject, Danger, Detection, etc.
 */
class ObjectPool<T>(
    private val factory: () -> T,
    private val reset: (T) -> Unit = {},
    initialSize: Int = 0,
    val maxSize: Int = 1000
) {
    private val available = ConcurrentLinkedQueue<T>()
    private val inUse = AtomicInteger(0)
    private val createdCount = AtomicInteger(0)

    init {
        repeat(initialSize) {
            available.add(factory())
            createdCount.incrementAndGet()
        }
    }

    /** Obtiene un objeto del pool o crea uno nuevo si está vacío */
    fun acquire(): T {
        val obj = available.poll() ?: factory().also { createdCount.incrementAndGet() }
        inUse.incrementAndGet()
        return obj
    }

    /** Devuelve un objeto al pool */
    fun release(obj: T) {
        reset(obj)
        if (available.size < maxSize) {
            available.add(obj)
        }
        inUse.decrementAndGet()
    }

    /** Estadísticas del pool */
    data class Stats(
        val available: Int,
        val inUse: Int,
        val created: Int,
        val maxSize: Int
    )

    fun stats(): Stats = Stats(
        available = available.size,
        inUse = inUse.get(),
        created = createdCount.get(),
        maxSize = maxSize
    )

    /** Limpia el pool */
    fun clear() {
        available.clear()
        inUse.set(0)
    }
}

/**
 * Pool especializado para arrays primitivos (evita boxing)
 */
class PrimitiveArrayPool {
    private val intArrays = mutableMapOf<Int, ConcurrentLinkedQueue<IntArray>>()
    private val floatArrays = mutableMapOf<Int, ConcurrentLinkedQueue<FloatArray>>()
    private val longArrays = mutableMapOf<Int, ConcurrentLinkedQueue<LongArray>>()

    fun acquireIntArray(size: Int): IntArray {
        val queue = intArrays.getOrPut(size) { ConcurrentLinkedQueue() }
        return queue.poll() ?: IntArray(size)
    }

    fun releaseIntArray(array: IntArray) {
        val queue = intArrays.getOrPut(array.size) { ConcurrentLinkedQueue() }
        if (queue.size < 100) queue.add(array)
    }

    fun acquireFloatArray(size: Int): FloatArray {
        val queue = floatArrays.getOrPut(size) { ConcurrentLinkedQueue() }
        return queue.poll() ?: FloatArray(size)
    }

    fun releaseFloatArray(array: FloatArray) {
        val queue = floatArrays.getOrPut(array.size) { ConcurrentLinkedQueue() }
        if (queue.size < 100) queue.add(array)
    }

    fun acquireLongArray(size: Int): LongArray {
        val queue = longArrays.getOrPut(size) { ConcurrentLinkedQueue() }
        return queue.poll() ?: LongArray(size)
    }

    fun releaseLongArray(array: LongArray) {
        val queue = longArrays.getOrPut(array.size) { ConcurrentLinkedQueue() }
        if (queue.size < 100) queue.add(array)
    }
}

/**
 * Pool global para arrays primitivos (singleton)
 */
object GlobalPrimitiveArrays {
    val instance = PrimitiveArrayPool()
}

/**
 * Extensiones para uso fácil de pools
 */
fun <T> ObjectPool<T>.use(block: (T) -> Unit) {
    val obj = acquire()
    try {
        block(obj)
    } finally {
        release(obj)
    }
}

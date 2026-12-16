package com.pulsebento.monitor.data.telemetry

/**
 * Thread-safe fixed-capacity ring buffer for telemetry time-series samples.
 */
class HistoryBuffer(val capacity: Int = 20) {
    init {
        require(capacity > 0) { "Capacity must be positive" }
    }

    private val buffer = ArrayDeque<Float>(capacity)

    @Synchronized
    fun add(value: Float) {
        if (buffer.size >= capacity) {
            buffer.removeFirst()
        }
        buffer.addLast(value)
    }

    @Synchronized
    fun snapshot(): List<Float> = buffer.toList()

    @Synchronized
    fun latest(): Float? = buffer.lastOrNull()

    @Synchronized
    fun peak(): Float = if (buffer.isEmpty()) 0f else buffer.max()

    @Synchronized
    fun average(): Float = if (buffer.isEmpty()) 0f else buffer.average().toFloat()

    @Synchronized
    fun clear() {
        buffer.clear()
    }

    @Synchronized
    fun size(): Int = buffer.size
}

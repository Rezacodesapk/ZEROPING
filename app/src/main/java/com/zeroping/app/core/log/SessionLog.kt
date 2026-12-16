package com.zeroping.app.core.log

object SessionLog {
    private val lines = ArrayDeque<String>()
    private const val MAX = 40

    @Synchronized
    fun i(msg: String) = append("I", msg)

    @Synchronized
    fun w(msg: String) = append("W", msg)

    @Synchronized
    fun e(msg: String) = append("E", msg)

    @Synchronized
    private fun append(level: String, msg: String) {
        lines.addFirst("$level: $msg")
        while (lines.size > MAX) lines.removeLast()
    }

    @Synchronized
    fun snapshot(): List<String> = lines.toList()

    @Synchronized
    fun clear() = lines.clear()
}

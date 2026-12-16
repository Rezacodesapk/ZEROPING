package com.zeroping.app.core.net

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import java.net.InetSocketAddress
import java.net.Socket
import kotlin.system.measureTimeMillis

object LatencyProbe {
    data class Result(
        val address: String,
        val port: Int,
        val rttMs: Int?,
        val ok: Boolean,
    )

    suspend fun probe(address: String, port: Int, timeoutMs: Int = 2500): Result =
        withContext(Dispatchers.IO) {
            var rtt: Int? = null
            var ok = false
            try {
                val elapsed = measureTimeMillis {
                    Socket().use { socket ->
                        socket.connect(InetSocketAddress(address, port), timeoutMs)
                        ok = true
                    }
                }
                rtt = elapsed.toInt()
            } catch (_: Exception) {
                ok = false
            }
            Result(address, port, rtt, ok)
        }

    suspend fun probeAll(
        targets: List<Pair<String, Int>>,
        timeoutMs: Int = 2500,
        parallelism: Int = 16,
    ): Map<String, Result> = coroutineScope {
        targets
            .chunked(parallelism.coerceAtLeast(1))
            .flatMap { chunk ->
                chunk.map { (host, port) ->
                    async { "${host}:${port}" to probe(host, port, timeoutMs) }
                }.awaitAll()
            }
            .toMap()
    }
}

package com.zeroping.vpn.engine

import android.content.Context
import android.net.VpnService
import android.os.ParcelFileDescriptor
import android.util.Log
import java.io.File

/**
 * Thin reflective wrapper around sing-box libbox so compile works even if
 * method names differ slightly across AAR builds.
 */
class LibboxRuntime(private val context: Context) {

    private var serviceObj: Any? = null
    private var tunFd: ParcelFileDescriptor? = null

    fun start(vpnService: VpnService, fullConfigJson: String): Result<Unit> {
        return try {
            val boxPkg = "io.nekohasekai.libbox"
            // setup
            try {
                val boxCls = Class.forName("$boxPkg.BoxService")
                // Libbox.setup(basePath, workingPath, tempPath, fixAndroidStack)
                val setupCls = Class.forName("$boxPkg.Libbox")
                val base = File(context.filesDir, "sb").apply { mkdirs() }
                val setup = setupCls.methods.firstOrNull { it.name == "setup" }
                setup?.invoke(
                    null,
                    base.absolutePath,
                    base.absolutePath,
                    File(context.cacheDir, "sb").apply { mkdirs() }.absolutePath,
                    false,
                )
            } catch (t: Throwable) {
                Log.w(TAG, "Libbox.setup skipped: ${t.message}")
            }

            // Build TUN interface
            val builder = vpnService.Builder()
                .setSession("ZERO PiNG")
                .setMtu(9000)
                .addAddress("172.19.0.1", 30)
                .addDnsServer("1.1.1.1")
                .addRoute("0.0.0.0", 0)
            try {
                builder.addRoute("::", 0)
            } catch (_: Exception) {}
            builder.setBlocking(true)
            val pfd = builder.establish()
                ?: return Result.failure(IllegalStateException("VPN permission not granted or establish() null"))
            tunFd = pfd

            // Try newService / start
            val libbox = Class.forName("$boxPkg.Libbox")
            val newService = libbox.methods.firstOrNull {
                it.name == "newService" && it.parameterTypes.size in 1..3
            }
            if (newService != null) {
                serviceObj = when (newService.parameterTypes.size) {
                    1 -> newService.invoke(null, fullConfigJson)
                    2 -> newService.invoke(null, fullConfigJson, pfd.fd)
                    else -> newService.invoke(null, fullConfigJson, pfd.fd, null)
                }
                serviceObj?.javaClass?.methods?.firstOrNull { it.name == "start" && it.parameterTypes.isEmpty() }
                    ?.invoke(serviceObj)
                Log.i(TAG, "libbox service started")
                Result.success(Unit)
            } else {
                // Fallback: TUN only — still not a real proxy path
                Result.failure(IllegalStateException("libbox newService not found in AAR"))
            }
        } catch (t: Throwable) {
            Log.e(TAG, "start failed", t)
            closeTun()
            Result.failure(t)
        }
    }

    fun stop() {
        try {
            serviceObj?.javaClass?.methods?.firstOrNull { it.name == "close" || it.name == "stop" }
                ?.invoke(serviceObj)
        } catch (_: Throwable) {}
        serviceObj = null
        closeTun()
    }

    fun readTraffic(): Pair<Long, Long> {
        return try {
            val s = serviceObj ?: return 0L to 0L
            val m = s.javaClass.methods.firstOrNull { it.name.contains("traffic", true) || it.name.contains("status", true) }
            // best-effort; many builds expose CommandClient instead
            0L to 0L
        } catch (_: Throwable) {
            0L to 0L
        }
    }

    private fun closeTun() {
        try { tunFd?.close() } catch (_: Exception) {}
        tunFd = null
    }

    companion object {
        private const val TAG = "LibboxRuntime"
    }
}

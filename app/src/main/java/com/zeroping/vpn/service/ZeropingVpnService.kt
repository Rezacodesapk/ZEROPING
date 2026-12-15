package com.zeroping.vpn.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import com.zeroping.vpn.MainActivity
import com.zeroping.vpn.R
import com.zeroping.vpn.engine.LibboxRuntime
import com.zeroping.vpn.engine.SingBoxConfigBuilder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class ZeropingVpnService : android.net.VpnService() {

    private var runtime: LibboxRuntime? = null
    private var trafficJob: Job? = null
    private val scope = CoroutineScope(Dispatchers.IO)
    private var lastName: String = "ZEROPiNG"

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                val name = intent.getStringExtra(EXTRA_NAME) ?: "ZEROPiNG"
                val outbound = intent.getStringExtra(EXTRA_OUTBOUND).orEmpty()
                lastName = name
                startForeground(NOTIF_ID, notification("$name · connecting"))
                broadcast(STATE_CONNECTING, name, null)
                scope.launch { startCore(outbound, name) }
            }
            ACTION_STOP -> {
                stopCore()
                broadcast(STATE_DISCONNECTED, lastName, "stopped")
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
            else -> if (runtime == null) stopSelf()
        }
        return START_STICKY
    }

    private fun startCore(outboundJson: String, name: String) {
        try {
            if (outboundJson.isBlank()) {
                fail("empty config")
                return
            }
            val full = SingBoxConfigBuilder.build(outboundJson)
            val rt = LibboxRuntime(applicationContext)
            val result = rt.start(this, full)
            if (result.isFailure) {
                fail(result.exceptionOrNull()?.message ?: "libbox start failed")
                return
            }
            runtime = rt
            broadcast(STATE_CONNECTED, name, null)
            startForeground(NOTIF_ID, notification("$name · connected"))
            trafficJob?.cancel()
            trafficJob = scope.launch {
                var up = 0L
                var down = 0L
                while (isActive) {
                    val (u, d) = runtime?.readTraffic() ?: (0L to 0L)
                    if (u > 0 || d > 0) {
                        up = u; down = d
                    }
                    broadcastTraffic(up, down)
                    delay(2000)
                }
            }
        } catch (t: Throwable) {
            Log.e(TAG, "startCore", t)
            fail(t.message ?: "error")
        }
    }

    private fun fail(msg: String) {
        broadcast(STATE_ERROR, lastName, msg)
        stopCore()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun stopCore() {
        trafficJob?.cancel()
        trafficJob = null
        try { runtime?.stop() } catch (_: Exception) {}
        runtime = null
    }

    override fun onRevoke() {
        stopCore()
        broadcast(STATE_DISCONNECTED, lastName, "revoked")
        stopSelf()
    }

    override fun onDestroy() {
        stopCore()
        super.onDestroy()
    }

    private fun broadcast(state: String, name: String, error: String?) {
        val i = Intent(ACTION_STATE).setPackage(packageName)
        i.putExtra(EXTRA_STATE, state)
        i.putExtra(EXTRA_NAME, name)
        if (error != null) i.putExtra(EXTRA_ERROR, error)
        sendBroadcast(i)
    }

    private fun broadcastTraffic(up: Long, down: Long) {
        val i = Intent(ACTION_TRAFFIC).setPackage(packageName)
        i.putExtra(EXTRA_UP, up)
        i.putExtra(EXTRA_DOWN, down)
        sendBroadcast(i)
    }

    private fun notification(text: String): Notification {
        val channelId = "zeroping_vpn"
        if (Build.VERSION.SDK_INT >= 26) {
            val nm = getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(
                NotificationChannel(channelId, "VPN", NotificationManager.IMPORTANCE_LOW)
            )
        }
        val pi = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(this, channelId)
            .setContentTitle("ZERO PiNG VPN")
            .setContentText(text)
            .setSmallIcon(R.drawable.logo)
            .setContentIntent(pi)
            .setOngoing(true)
            .build()
    }

    companion object {
        private const val TAG = "ZeropingVpnService"
        const val ACTION_START = "com.zeroping.vpn.START"
        const val ACTION_STOP = "com.zeroping.vpn.STOP"
        const val ACTION_STATE = "com.zeroping.vpn.STATE"
        const val ACTION_TRAFFIC = "com.zeroping.vpn.TRAFFIC"
        const val EXTRA_OUTBOUND = "outbound"
        const val EXTRA_NAME = "name"
        const val EXTRA_STATE = "state"
        const val EXTRA_ERROR = "error"
        const val EXTRA_UP = "up"
        const val EXTRA_DOWN = "down"
        const val STATE_CONNECTING = "connecting"
        const val STATE_CONNECTED = "connected"
        const val STATE_DISCONNECTED = "disconnected"
        const val STATE_ERROR = "error"
        private const val NOTIF_ID = 42
    }
}

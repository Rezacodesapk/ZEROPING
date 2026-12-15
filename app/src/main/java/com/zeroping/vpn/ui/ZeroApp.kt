package com.zeroping.vpn.ui

import android.Manifest
import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.VpnService
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Link
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.zeroping.vpn.Protocol
import com.zeroping.vpn.Server
import com.zeroping.vpn.service.ZeropingVpnService
import com.zeroping.vpn.subscription.ShareLinkParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

enum class Tab { HOME, SERVERS, SUB, MORE }

@Composable
fun ZeroApp() {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var tab by rememberSaveable { mutableStateOf(Tab.HOME) }
    var servers by remember { mutableStateOf(listOf<Server>()) }
    var selected by remember { mutableStateOf<Server?>(null) }
    var connected by remember { mutableStateOf(false) }
    var connecting by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf("آماده") }
    var upBytes by remember { mutableStateOf(0L) }
    var downBytes by remember { mutableStateOf(0L) }
    var subInfo by remember { mutableStateOf("") }
    var pendingConnect by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val prefs = ctx.getSharedPreferences("zp", Context.MODE_PRIVATE)
        val blob = prefs.getString("nodes", "").orEmpty()
        if (blob.isNotEmpty()) {
            val parsed = ShareLinkParser.parseSubscriptionBody(blob)
            servers = parsed.map {
                Server(it.name, -1, Protocol.from(it.protocol), it.outboundJson, it.rawLink)
            }
            if (servers.isNotEmpty()) selected = servers.first()
        }
    }

    val vpnPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK && pendingConnect) {
            pendingConnect = false
            startVpn(ctx, selected)
            connecting = true
            statusText = "در حال اتصال…"
        } else {
            pendingConnect = false
            connecting = false
            statusText = "مجوز VPN رد شد"
            Toast.makeText(ctx, "مجوز VPN لازم است", Toast.LENGTH_SHORT).show()
        }
    }

    val notifPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= 33) {
            if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    DisposableEffect(Unit) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context?, intent: Intent?) {
                when (intent?.action) {
                    ZeropingVpnService.ACTION_STATE -> {
                        when (intent.getStringExtra(ZeropingVpnService.EXTRA_STATE)) {
                            ZeropingVpnService.STATE_CONNECTING -> {
                                connecting = true
                                connected = false
                                statusText = "در حال اتصال…"
                            }
                            ZeropingVpnService.STATE_CONNECTED -> {
                                connecting = false
                                connected = true
                                statusText = "متصل"
                            }
                            ZeropingVpnService.STATE_DISCONNECTED -> {
                                connecting = false
                                connected = false
                                statusText = "قطع"
                                upBytes = 0; downBytes = 0
                            }
                            ZeropingVpnService.STATE_ERROR -> {
                                connecting = false
                                connected = false
                                val err = intent.getStringExtra(ZeropingVpnService.EXTRA_ERROR) ?: "خطا"
                                statusText = err
                                Toast.makeText(ctx, err, Toast.LENGTH_LONG).show()
                            }
                        }
                    }
                    ZeropingVpnService.ACTION_TRAFFIC -> {
                        upBytes = intent.getLongExtra(ZeropingVpnService.EXTRA_UP, 0L)
                        downBytes = intent.getLongExtra(ZeropingVpnService.EXTRA_DOWN, 0L)
                    }
                }
            }
        }
        val f = IntentFilter().apply {
            addAction(ZeropingVpnService.ACTION_STATE)
            addAction(ZeropingVpnService.ACTION_TRAFFIC)
        }
        ContextCompat.registerReceiver(ctx, receiver, f, ContextCompat.RECEIVER_NOT_EXPORTED)
        onDispose { try { ctx.unregisterReceiver(receiver) } catch (_: Exception) {} }
    }

    fun toggle() {
        if (connected || connecting) {
            val i = Intent(ctx, ZeropingVpnService::class.java).setAction(ZeropingVpnService.ACTION_STOP)
            ctx.startService(i)
            return
        }
        val s = selected
        if (s == null || s.outboundJson.isBlank()) {
            Toast.makeText(ctx, "اول اشتراک/سرور واقعی وارد کن", Toast.LENGTH_SHORT).show()
            tab = Tab.SUB
            return
        }
        val prep = VpnService.prepare(ctx)
        if (prep != null) {
            pendingConnect = true
            vpnPermission.launch(prep)
        } else {
            startVpn(ctx, s)
            connecting = true
            statusText = "در حال اتصال…"
        }
    }

    fun importBody(body: String) {
        scope.launch {
            val nodes = withContext(Dispatchers.Default) {
                ShareLinkParser.parseSubscriptionBody(body)
            }
            if (nodes.isEmpty()) {
                Toast.makeText(ctx, "هیچ کانفیگی پیدا نشد", Toast.LENGTH_SHORT).show()
                return@launch
            }
            servers = nodes.map {
                Server(it.name, -1, Protocol.from(it.protocol), it.outboundJson, it.rawLink)
            }
            selected = servers.first()
            ctx.getSharedPreferences("zp", Context.MODE_PRIVATE).edit()
                .putString("nodes", body).apply()
            Toast.makeText(ctx, "${servers.size} سرور اضافه شد", Toast.LENGTH_SHORT).show()
            tab = Tab.SERVERS
        }
    }

    fun importUrl(url: String) {
        scope.launch {
            try {
                statusText = "دانلود ساب…"
                val body = withContext(Dispatchers.IO) {
                    val conn = URL(url.trim()).openConnection() as HttpURLConnection
                    conn.connectTimeout = 15000
                    conn.readTimeout = 20000
                    conn.instanceFollowRedirects = true
                    val userinfo = conn.getHeaderField("subscription-userinfo")
                        ?: conn.getHeaderField("Subscription-Userinfo")
                    if (!userinfo.isNullOrBlank()) {
                        subInfo = userinfo
                    }
                    conn.inputStream.bufferedReader().readText()
                }
                importBody(body)
            } catch (t: Throwable) {
                Toast.makeText(ctx, "خطا: ${t.message}", Toast.LENGTH_LONG).show()
                statusText = "خطا در ساب"
            }
        }
    }

    Scaffold(
        bottomBar = {
            NavigationBar {
                NavigationBarItem(tab == Tab.HOME, { tab = Tab.HOME },
                    { Icon(Icons.Default.Home, null) }, label = { Text("خانه") })
                NavigationBarItem(tab == Tab.SERVERS, { tab = Tab.SERVERS },
                    { Icon(Icons.Default.List, null) }, label = { Text("سرورها") })
                NavigationBarItem(tab == Tab.SUB, { tab = Tab.SUB },
                    { Icon(Icons.Default.Link, null) }, label = { Text("اشتراک") })
                NavigationBarItem(tab == Tab.MORE, { tab = Tab.MORE },
                    { Icon(Icons.Default.MoreHoriz, null) }, label = { Text("بیشتر") })
            }
        }
    ) { pad ->
        val mod = Modifier.padding(pad)
        when (tab) {
            Tab.HOME -> HomeScreen(
                server = selected,
                connected = connected,
                connecting = connecting,
                statusText = statusText,
                upBytes = upBytes,
                downBytes = downBytes,
                onToggle = { toggle() },
                modifier = mod,
            )
            Tab.SERVERS -> ServersScreen(
                servers = servers,
                selected = selected,
                onSelect = { selected = it },
                modifier = mod,
            )
            Tab.SUB -> SubscriptionScreen(
                subInfo = subInfo,
                onImportUrl = { importUrl(it) },
                onImportBody = { importBody(it) },
                modifier = mod,
            )
            Tab.MORE -> MoreScreens(modifier = mod)
        }
    }
}

private fun startVpn(ctx: Context, server: Server?) {
    if (server == null) return
    val i = Intent(ctx, ZeropingVpnService::class.java).apply {
        action = ZeropingVpnService.ACTION_START
        putExtra(ZeropingVpnService.EXTRA_NAME, server.name)
        putExtra(ZeropingVpnService.EXTRA_OUTBOUND, server.outboundJson)
    }
    ContextCompat.startForegroundService(ctx, i)
}

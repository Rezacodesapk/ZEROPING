package com.zeroping.vpn.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zeroping.vpn.R
import com.zeroping.vpn.Server

@Composable
fun HomeScreen(
    server: Server?,
    connected: Boolean,
    connecting: Boolean,
    statusText: String,
    upBytes: Long,
    downBytes: Long,
    onToggle: () -> Unit,
    modifier: Modifier,
) {
    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(
                painterResource(R.drawable.logo), null,
                Modifier.size(46.dp).clip(RoundedCornerShape(13.dp)),
            )
            Column(Modifier.padding(start = 12.dp).weight(1f)) {
                Text("ZERO PiNG", fontWeight = FontWeight.Black, fontSize = 18.sp)
                Text("PRIVATE NETWORK", color = Muted, fontSize = 10.sp, letterSpacing = 2.sp)
            }
            val color = when {
                connected -> Green
                connecting -> Color(0xFFFFC107)
                else -> Muted
            }
            Text("● $statusText", color = color, fontSize = 12.sp)
        }

        Box(Modifier.fillMaxWidth().panel().padding(vertical = 18.dp), Alignment.Center) {
            PowerRing(connected || connecting, onToggle)
        }

        Row(Modifier.fillMaxWidth().panel().padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("سرور انتخاب‌شده", color = Ruby, fontSize = 11.sp)
                Text(server?.name ?: "هیچ سروری انتخاب نشده", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Text(server?.protocol?.title ?: "—", color = Muted, fontSize = 12.sp)
            }
            if (server != null && server.ping >= 0) {
                Text("${server.ping} ms", color = Green, fontWeight = FontWeight.Bold)
            }
        }

        if (connected) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard("↑ آپلود", formatBytes(upBytes), Modifier.weight(1f))
                StatCard("↓ دانلود", formatBytes(downBytes), Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun StatCard(title: String, value: String, modifier: Modifier) {
    Column(modifier.panel().padding(14.dp)) {
        Text(title, color = Muted, fontSize = 11.sp)
        Text(value, fontWeight = FontWeight.Bold, fontSize = 16.sp)
    }
}

@Composable
private fun PowerRing(active: Boolean, onToggle: () -> Unit) {
    val ring = if (active) Green else Ruby
    Box(
        Modifier
            .size(160.dp)
            .clip(RoundedCornerShape(999.dp))
            .clickable(role = Role.Button, onClick = onToggle),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.sweepGradient(listOf(ring, ring.copy(alpha = 0.2f), ring)),
                style = Stroke(width = 10.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(30f, 18f))),
            )
            drawCircle(color = Color(0xFF1A1A1A), radius = size.minDimension / 2 - 18.dp.toPx())
        }
        Text(if (active) "قطع" else "اتصال", fontWeight = FontWeight.Black, fontSize = 20.sp)
    }
}

private fun formatBytes(b: Long): String {
    if (b < 1024) return "$b B"
    val kb = b / 1024.0
    if (kb < 1024) return String.format("%.1f KB", kb)
    val mb = kb / 1024.0
    if (mb < 1024) return String.format("%.2f MB", mb)
    return String.format("%.2f GB", mb / 1024.0)
}

package com.zeroping.vpn.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val Muted = Color(0xFF858492)
val Line = Color(0xFF2B2B38)
val Green = Color(0xFF42D6A0)
val PanelBrush = Brush.linearGradient(listOf(Color(0xFF17171F), Color(0xFF101016)))

fun Modifier.panel(): Modifier = clip(RoundedCornerShape(20.dp))
    .background(PanelBrush).border(1.dp, Line, RoundedCornerShape(20.dp))

@Composable
fun GlassBar(items: List<Pair<String, String>>, selected: Int, onSelect: (Int) -> Unit) {
    val shape = RoundedCornerShape(28.dp)
    Row(
        Modifier.navigationBarsPadding().padding(horizontal = 16.dp, vertical = 10.dp)
            .fillMaxWidth().clip(shape).background(Color(0xF216161F))
            .border(1.dp, Color(0x40FF4D75), shape).padding(6.dp),
    ) {
        items.forEachIndexed { i, (icon, title) ->
            val active = i == selected
            Column(
                Modifier.weight(1f).clip(RoundedCornerShape(22.dp))
                    .background(if (active) Color(0xFF3A101F) else Color.Transparent)
                    .selectable(active, role = Role.Tab) { onSelect(i) }
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(icon, color = if (active) Ruby else Muted, fontSize = 20.sp)
                Text(title, color = if (active) Color.White else Muted, fontSize = 11.sp)
            }
        }
    }
}

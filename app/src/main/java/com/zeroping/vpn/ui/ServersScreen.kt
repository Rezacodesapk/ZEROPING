package com.zeroping.vpn.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zeroping.vpn.Server

@Composable
fun ServersScreen(
    servers: List<Server>,
    selected: Server?,
    onSelect: (Server) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (servers.isEmpty()) {
        Page("سرورها", modifier) {
            Info("لیست خالی", "از تب اشتراک یک لینک واقعی وارد کن")
        }
        return
    }
    LazyColumn(
        modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            Text("سرورها (${servers.size})", style = androidx.compose.material3.MaterialTheme.typography.headlineSmall)
        }
        items(servers, key = { it.name + it.rawLink }) { s ->
            val isSel = selected?.rawLink == s.rawLink && selected.name == s.name
            Row(
                Modifier
                    .fillMaxWidth()
                    .panel()
                    .clickable { onSelect(s) }
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(s.name, fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal)
                    Text(s.protocol.title, color = Muted, fontSize = 12.sp)
                }
                if (isSel) Text("✓", color = Green, fontWeight = FontWeight.Bold)
            }
        }
    }
}

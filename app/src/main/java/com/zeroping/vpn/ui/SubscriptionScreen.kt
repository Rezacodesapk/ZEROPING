package com.zeroping.vpn.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.unit.dp

@Composable
fun SubscriptionScreen(
    subInfo: String,
    onImportUrl: (String) -> Unit,
    onImportBody: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var url by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    val clip = LocalClipboardManager.current

    Page("اشتراک", modifier) {
        if (subInfo.isNotBlank()) {
            Info("حجم / انقضا (از هدر ساب)", subInfo)
        }
        OutlinedTextField(
            value = url,
            onValueChange = { url = it },
            label = { Text("لینک اشتراک") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
        )
        Button(onClick = { if (url.isNotBlank()) onImportUrl(url) }, modifier = Modifier.fillMaxWidth()) {
            Text("وارد کردن از لینک")
        }
        OutlinedTextField(
            value = body,
            onValueChange = { body = it },
            label = { Text("پیست کانفیگ / متن ساب") },
            modifier = Modifier.fillMaxWidth().heightIn(min = 120.dp),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = {
                val t = clip.getText()?.text.orEmpty()
                if (t.isNotBlank()) body = t
            }) { Text("از کلیپ‌بورد") }
            Button(onClick = { if (body.isNotBlank()) onImportBody(body) }) {
                Text("افزودن")
            }
        }
        Info("نکته", "کانفیگ فیک وجود ندارد. فقط لینک واقعی.")
    }
}

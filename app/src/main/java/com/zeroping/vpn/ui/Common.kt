package com.zeroping.vpn.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun Page(title: String, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) =
    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        Arrangement.spacedBy(10.dp),
    ) {
        Text(title, style = MaterialTheme.typography.headlineSmall)
        content()
    }

@Composable
fun Info(title: String, value: String, onClick: () -> Unit = {}) =
    Column(Modifier.fillMaxWidth().panel().clickable(onClick = onClick).padding(18.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        if (value.isNotEmpty()) Text(value, color = Muted)
    }

@Composable
fun Toggle(title: String, initial: Boolean = false) {
    var on by rememberSaveable(key = title) { mutableStateOf(initial) }
    ListItem(headlineContent = { Text(title) }, trailingContent = { Switch(on, { on = it }) })
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Choice(title: String, options: List<String>) {
    var selected by rememberSaveable(key = title) { mutableStateOf(options.first()) }
    Text(title, style = MaterialTheme.typography.titleMedium)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { FilterChip(selected == it, { selected = it }, { Text(it) }) }
    }
}

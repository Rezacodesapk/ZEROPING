package com.zeroping.vpn.ui

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

val Ruby = Color(0xFFED2448)
private val Panel = Color(0xFF15151D)
private val Colors = darkColorScheme(
    primary = Ruby, onPrimary = Color.White,
    background = Color(0xFF09090D), onBackground = Color(0xFFF4F3F7),
    surface = Color(0xFF09090D), onSurface = Color(0xFFF4F3F7),
    surfaceVariant = Panel, surfaceContainerHighest = Panel,
    onSurfaceVariant = Color(0xFFB4B3C0), secondaryContainer = Color(0xFF3A101F),
    outline = Color(0xFF3A3A48),
)

@Composable
fun ZeroTheme(content: @Composable () -> Unit) = MaterialTheme(
    colorScheme = Colors,
    shapes = Shapes(medium = RoundedCornerShape(20.dp)),
    content = content,
)

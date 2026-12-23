package com.abolfazl.avatarstudio.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

@Composable
fun AvatarStudioTheme(content: @Composable () -> Unit) {
    val colors = darkColorScheme(
        primary = Color(0xFF9CB8FF),
        onPrimary = Color(0xFF102044),
        secondary = Color(0xFF6DD6C3),
        background = Color(0xFF0B1020),
        surface = Color(0xFF151D30),
        onSurface = Color(0xFFF1F4FA),
        onBackground = Color(0xFFF1F4FA)
    )
    MaterialTheme(colorScheme = colors, content = content)
}
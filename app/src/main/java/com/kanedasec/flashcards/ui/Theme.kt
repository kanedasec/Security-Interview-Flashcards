package com.kanedasec.flashcards.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val CyberScheme = darkColorScheme(
    primary = Color(0xFF00F6FF),
    onPrimary = Color(0xFF05101F),
    secondary = Color(0xFFFF2AA1),
    onSecondary = Color(0xFF1A0412),
    tertiary = Color(0xFFFFE54D),
    onTertiary = Color(0xFF1C1700),
    background = Color(0xFF090714),
    onBackground = Color(0xFFECE9FF),
    surface = Color(0xFF171230),
    onSurface = Color(0xFFECE9FF),
)

@Composable
fun SecurityFlashcardsTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = CyberScheme,
        typography = MaterialTheme.typography,
        content = content,
    )
}

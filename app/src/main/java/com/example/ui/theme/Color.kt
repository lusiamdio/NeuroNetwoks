package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Neuro NetWorks Dark Executive Glassmorphism Palette
val ObsidianBg = Color(0xFF0A0A0C)
val SurfaceElevated = Color(0xFF12121A)
val SurfaceGlass = Color(0xFF171722)
val BorderWhiteSubtle = Color(0x14FFFFFF) // ~8% white
val BorderWhiteStrong = Color(0x26FFFFFF) // ~15% white

val ElectricCyan = Color(0xFF06B6D4)
val BrightCyan = Color(0xFF22D3EE)
val CyanGlow = Color(0x3306B6D4)
val CyanDeep = Color(0xFF083344)

val EmeraldAccent = Color(0xFF10B981)
val AmberAccent = Color(0xFFF59E0B)
val RedAccent = Color(0xFFEF4444)
val GoldAccent = Color(0xFFFBBF24)
val IndigoAccent = Color(0xFF6366F1)
val PinkAccent = Color(0xFFEC4899)
val OrangeAccent = Color(0xFFF97316)
val BlueAccent = Color(0xFF3B82F6)

val TextPrimary = Color(0xFFFFFFFF)
val TextSecondary = Color(0x99FFFFFF) // white 60%
val TextMuted = Color(0x66FFFFFF) // white 40%
val TextFaint = Color(0x4DFFFFFF) // white 30%

fun parseHexColor(hex: String?, fallback: Color = ElectricCyan): Color {
    if (hex.isNullOrBlank()) return fallback
    return try {
        val cleaned = hex.trim().removePrefix("#")
        val full = if (cleaned.length == 6) "FF$cleaned" else cleaned
        Color(full.toLong(16))
    } catch (_: Exception) {
        fallback
    }
}

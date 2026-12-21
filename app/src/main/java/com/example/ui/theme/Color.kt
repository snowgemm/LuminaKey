package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Arctic Crystal Light Palette (Liquid Glass Fallback)
val ArcticPrimary = Color(0xFF0E7490)
val ArcticOnPrimary = Color(0xFFFFFFFF)
val ArcticPrimaryContainer = Color(0xFFCFFAFE)
val ArcticOnPrimaryContainer = Color(0xFF083344)

val ArcticSecondary = Color(0xFF2563EB)
val ArcticOnSecondary = Color(0xFFFFFFFF)
val ArcticSecondaryContainer = Color(0xFFDBEAFE)
val ArcticOnSecondaryContainer = Color(0xFF1E3A8A)

val ArcticTertiary = Color(0xFF4F46E5)
val ArcticOnTertiary = Color(0xFFFFFFFF)
val ArcticTertiaryContainer = Color(0xFFE0E7FF)
val ArcticOnTertiaryContainer = Color(0xFF1E1B4B)

val ArcticBackground = Color(0xFFF0F6FA)
val ArcticOnBackground = Color(0xFF0B1924)
val ArcticSurface = Color(0xFFF6FAFD)
val ArcticOnSurface = Color(0xFF0F1F2C)
val ArcticSurfaceVariant = Color(0xFFDFEDF5)
val ArcticOnSurfaceVariant = Color(0xFF3E5566)
val ArcticOutline = Color(0xFF8AA4B5)
val ArcticOutlineVariant = Color(0xFFC5DBE8)

// Obsidian Liquid Dark Palette (Liquid Glass Fallback)
val ObsidianPrimary = Color(0xFF38BDF8)
val ObsidianOnPrimary = Color(0xFF042638)
val ObsidianPrimaryContainer = Color(0xFF0C4A6E)
val ObsidianOnPrimaryContainer = Color(0xFFE0F2FE)

val ObsidianSecondary = Color(0xFF818CF8)
val ObsidianOnSecondary = Color(0xFF14184E)
val ObsidianSecondaryContainer = Color(0xFF2B3178)
val ObsidianOnSecondaryContainer = Color(0xFFE0E7FF)

val ObsidianTertiary = Color(0xFF2DD4BF)
val ObsidianOnTertiary = Color(0xFF042F2E)
val ObsidianTertiaryContainer = Color(0xFF115E59)
val ObsidianOnTertiaryContainer = Color(0xFFCCFBF1)

val ObsidianBackground = Color(0xFF07111A)
val ObsidianOnBackground = Color(0xFFE8F3FA)
val ObsidianSurface = Color(0xFF0C1824)
val ObsidianOnSurface = Color(0xFFE8F3FA)
val ObsidianSurfaceVariant = Color(0xFF172838)
val ObsidianOnSurfaceVariant = Color(0xFF9FB8C9)
val ObsidianOutline = Color(0xFF476378)
val ObsidianOutlineVariant = Color(0xFF243B4E)

// Semantic Status Tokens
val ShieldEmerald = Color(0xFF10B981)
val EcoAmber = Color(0xFFF59E0B)
val AlertRose = Color(0xFFF43F5E)

fun parseHexColor(hex: String, fallback: Color): Color {
    return try {
        val cleaned = hex.trim().removePrefix("#")
        when (cleaned.length) {
            6 -> Color(("FF$cleaned").toLong(16))
            8 -> Color(cleaned.toLong(16))
            else -> fallback
        }
    } catch (_: Exception) {
        fallback
    }
}

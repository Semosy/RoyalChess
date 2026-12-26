package com.royalchess.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** True when the UI language is Arabic. Provided once at the app root. */
val LocalArabic = staticCompositionLocalOf { false }

@Composable
fun tr(en: String, ar: String): String = if (LocalArabic.current) ar else en

data class BoardTheme(
    val id: String,
    val nameEn: String,
    val nameAr: String,
    val light: Color,
    val dark: Color,
    val frameOuter: Color,
    val frameInner: Color,
    val bgTop: Color,
    val bgBottom: Color,
    val whiteFill: Color,
    val whiteEdge: Color,
    val blackFill: Color,
    val blackEdge: Color,
    val accent: Color,
    val veins: Boolean = false,
    val grid: Boolean = false,
)

val INK = Color(0xFFEDE7DA)
val INK_DIM = Color(0xFFA9A596)

val THEMES = listOf(
    BoardTheme(
        id = "carrara", nameEn = "Carrara marble", nameAr = "رخام كرارا",
        light = Color(0xFFECE7DC), dark = Color(0xFF5E7673),
        frameOuter = Color(0xFFC9A468), frameInner = Color(0xFF6B4F2A),
        bgTop = Color(0xFF10201F), bgBottom = Color(0xFF050B0B),
        whiteFill = Color(0xFFFFF7E6), whiteEdge = Color(0xFF2A2118),
        blackFill = Color(0xFF1B1E24), blackEdge = Color(0xFFD9B77A),
        accent = Color(0xFFE2B857), veins = true,
    ),
    BoardTheme(
        id = "walnut", nameEn = "Walnut & maple", nameAr = "جوز وقيقب",
        light = Color(0xFFE6CBA3), dark = Color(0xFF9A6A43),
        frameOuter = Color(0xFF6B4228), frameInner = Color(0xFF2E1B0E),
        bgTop = Color(0xFF241810), bgBottom = Color(0xFF0C0705),
        whiteFill = Color(0xFFFBEFD8), whiteEdge = Color(0xFF3A2414),
        blackFill = Color(0xFF2A1A12), blackEdge = Color(0xFFEBC999),
        accent = Color(0xFFF0A84B),
    ),
    BoardTheme(
        id = "obsidian", nameEn = "Obsidian", nameAr = "سبج",
        light = Color(0xFF3B4152), dark = Color(0xFF171A23),
        frameOuter = Color(0xFF343A4D), frameInner = Color(0xFF0B0D13),
        bgTop = Color(0xFF0C0D16), bgBottom = Color(0xFF040508),
        whiteFill = Color(0xFFEAF6FF), whiteEdge = Color(0xFF0A0B12),
        blackFill = Color(0xFF0F1118), blackEdge = Color(0xFF35E6D5),
        accent = Color(0xFF35E6D5), grid = true,
    ),
    BoardTheme(
        id = "glacier", nameEn = "Glacier", nameAr = "جليد",
        light = Color(0xFFDCEAF4), dark = Color(0xFF7FA1BE),
        frameOuter = Color(0xFFC7D9E6), frameInner = Color(0xFF5F7F99),
        bgTop = Color(0xFF12304A), bgBottom = Color(0xFF081420),
        whiteFill = Color(0xFFFFFFFF), whiteEdge = Color(0xFF21445E),
        blackFill = Color(0xFF1D3447), blackEdge = Color(0xFFBFE3F7),
        accent = Color(0xFF6FD3FF),
    ),
)

fun themeById(id: String): BoardTheme = THEMES.firstOrNull { it.id == id } ?: THEMES[0]

val LEVEL_NAMES = listOf(
    "Newcomer" to "مبتدئ تماماً", "Beginner" to "مبتدئ", "Casual" to "هاوي",
    "Learner" to "متعلّم", "Club player" to "لاعب نادي", "Intermediate" to "متوسط",
    "Strong" to "قوي", "Advanced" to "متقدّم", "Expert" to "خبير", "Master" to "أستاذ",
)

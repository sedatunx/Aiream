package com.example.ui.theme

import androidx.compose.ui.graphics.Color

enum class ThemeMode(val key: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark"),
    OLED("oled");

    companion object {
        fun fromKey(key: String?): ThemeMode =
            entries.firstOrNull { it.key == key } ?: SYSTEM
    }
}

enum class AccentColor(val key: String, val swatch: Color) {
    AIREAM("aiream", Color(0xFFFF5232)),
    PURPLE("purple", Color(0xFF9C27F5)),
    BLUE("blue", Color(0xFF2979FF)),
    GREEN("green", Color(0xFF00B87C)),
    ORANGE("orange", Color(0xFFFF6D28)),
    RED("red", Color(0xFFEF3B57)),
    DYNAMIC("dynamic", Color(0xFF7B61FF));

    companion object {
        fun fromKey(key: String?): AccentColor =
            entries.firstOrNull { it.key == key } ?: AIREAM
    }
}

// Shared OLED true black surface tokens
val OledBlack = Color(0xFF000000)
val OledSurfaceLow = Color(0xFF070709)
val OledSurfaceContainer = Color(0xFF0E0E12)
val OledSurfaceHigh = Color(0xFF17171D)
val OledSurfaceHighest = Color(0xFF22222B)
val OledOutline = Color(0xFF2E2E3A)
val OledOutlineVariant = Color(0xFF1D1D26)

// Aiream Logo Theme (Default - Concept 02: Gece Mürdümü, Canlı Mercan, Günbatımı Turuncu, Açık Lavanta)
val AireamLightPrimary = Color(0xFFE03E22)
val AireamLightOnPrimary = Color(0xFFFFFFFF)
val AireamLightPrimaryContainer = Color(0xFFFFDBD2)
val AireamLightOnPrimaryContainer = Color(0xFF400A00)
val AireamLightSecondary = Color(0xFFD9720C)
val AireamLightSecondaryContainer = Color(0xFFF1EDFF)
val AireamLightOnSecondaryContainer = Color(0xFF1B132B)
val AireamLightTertiary = Color(0xFF6B48A8)

val AireamDarkPrimary = Color(0xFFFF7A59)
val AireamDarkOnPrimary = Color(0xFF3F0B00)
val AireamDarkPrimaryContainer = Color(0xFF5A1D12)
val AireamDarkOnPrimaryContainer = Color(0xFFFFDBD2)
val AireamDarkSecondary = Color(0xFFFFB661)
val AireamDarkSecondaryContainer = Color(0xFF4A2E52)
val AireamDarkOnSecondaryContainer = Color(0xFFF1EDFF)
val AireamDarkTertiary = Color(0xFFCBB8FF)

// Purple
val PurpleLightPrimary = Color(0xFF7B1FD6)
val PurpleLightOnPrimary = Color(0xFFFFFFFF)
val PurpleLightPrimaryContainer = Color(0xFFF1DAFF)
val PurpleLightOnPrimaryContainer = Color(0xFF2B0052)
val PurpleLightSecondary = Color(0xFFA032D4)
val PurpleLightSecondaryContainer = Color(0xFFF7D8FF)
val PurpleLightOnSecondaryContainer = Color(0xFF35004F)
val PurpleLightTertiary = Color(0xFFD62EB2)

val PurpleDarkPrimary = Color(0xFFD99EFF)
val PurpleDarkOnPrimary = Color(0xFF3D0073)
val PurpleDarkPrimaryContainer = Color(0xFF5D13A4)
val PurpleDarkOnPrimaryContainer = Color(0xFFF2DAFF)
val PurpleDarkSecondary = Color(0xFFEBA8FF)
val PurpleDarkSecondaryContainer = Color(0xFF6B1A91)
val PurpleDarkOnSecondaryContainer = Color(0xFFF9DEFF)
val PurpleDarkTertiary = Color(0xFFFF7BE8)

// Blue
val BlueLightPrimary = Color(0xFF1558D6)
val BlueLightPrimaryContainer = Color(0xFFD8E4FF)
val BlueLightOnPrimaryContainer = Color(0xFF001947)
val BlueLightSecondary = Color(0xFF2F6DB5)
val BlueLightSecondaryContainer = Color(0xFFD3E4FF)
val BlueLightOnSecondaryContainer = Color(0xFF001C3B)

val BlueDarkPrimary = Color(0xFFAEC7FF)
val BlueDarkOnPrimary = Color(0xFF002E6E)
val BlueDarkPrimaryContainer = Color(0xFF0043A1)
val BlueDarkOnPrimaryContainer = Color(0xFFD8E4FF)
val BlueDarkSecondary = Color(0xFF9FCAFF)
val BlueDarkSecondaryContainer = Color(0xFF1B4A80)
val BlueDarkOnSecondaryContainer = Color(0xFFD6E6FF)

// Green
val GreenLightPrimary = Color(0xFF007A53)
val GreenLightPrimaryContainer = Color(0xFF9DF7D2)
val GreenLightOnPrimaryContainer = Color(0xFF002114)
val GreenLightSecondary = Color(0xFF2B7A67)
val GreenLightSecondaryContainer = Color(0xFFC5EFE2)
val GreenLightOnSecondaryContainer = Color(0xFF00201A)

val GreenDarkPrimary = Color(0xFF6FE0B4)
val GreenDarkOnPrimary = Color(0xFF003824)
val GreenDarkPrimaryContainer = Color(0xFF005C3D)
val GreenDarkOnPrimaryContainer = Color(0xFFB3FAE0)
val GreenDarkSecondary = Color(0xFF8FD8C6)
val GreenDarkSecondaryContainer = Color(0xFF125245)
val GreenDarkOnSecondaryContainer = Color(0xFFC9F2E6)

// Orange
val OrangeLightPrimary = Color(0xFFC44700)
val OrangeLightPrimaryContainer = Color(0xFFFFDBD0)
val OrangeLightOnPrimaryContainer = Color(0xFF3B1100)
val OrangeLightSecondary = Color(0xFFB4531E)
val OrangeLightSecondaryContainer = Color(0xFFFFDFC8)
val OrangeLightOnSecondaryContainer = Color(0xFF371500)

val OrangeDarkPrimary = Color(0xFFFFB595)
val OrangeDarkOnPrimary = Color(0xFF5D1D00)
val OrangeDarkPrimaryContainer = Color(0xFF8C3100)
val OrangeDarkOnPrimaryContainer = Color(0xFFFFDBD0)
val OrangeDarkSecondary = Color(0xFFFFB985)
val OrangeDarkSecondaryContainer = Color(0xFF773611)
val OrangeDarkOnSecondaryContainer = Color(0xFFFFE2CC)

// Red
val RedLightPrimary = Color(0xFFBF1D3F)
val RedLightPrimaryContainer = Color(0xFFFFD9DE)
val RedLightOnPrimaryContainer = Color(0xFF400010)
val RedLightSecondary = Color(0xFFAB3551)
val RedLightSecondaryContainer = Color(0xFFFFD8E0)
val RedLightOnSecondaryContainer = Color(0xFF3E0014)

val RedDarkPrimary = Color(0xFFFFB2BD)
val RedDarkOnPrimary = Color(0xFF67001B)
val RedDarkPrimaryContainer = Color(0xFF910E2D)
val RedDarkOnPrimaryContainer = Color(0xFFFFD9DE)
val RedDarkSecondary = Color(0xFFFFB1C2)
val RedDarkSecondaryContainer = Color(0xFF791F38)
val RedDarkOnSecondaryContainer = Color(0xFFFFDCE3)

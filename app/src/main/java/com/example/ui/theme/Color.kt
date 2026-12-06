package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Light Palette — Architectural Utility & Precision (Limestone Alabaster + Deep Slate Teal + Industrial Copper)
val SlateTealPrimary = Color(0xFF0F4C5C)
val SlateTealOnPrimary = Color(0xFFFFFFFF)
val SlateTealContainer = Color(0xFFCDE9F0)
val SlateTealOnContainer = Color(0xFF05242D)

val CopperAmberSecondary = Color(0xFFC86D0B)
val CopperAmberOnSecondary = Color(0xFFFFFFFF)
val CopperAmberContainer = Color(0xFFFFE4C4)
val CopperAmberOnContainer = Color(0xFF3A1D00)

val BlueprintCobaltTertiary = Color(0xFF1D63B8)
val BlueprintCobaltOnTertiary = Color(0xFFFFFFFF)
val BlueprintCobaltContainer = Color(0xFFD7E6FF)
val BlueprintCobaltOnContainer = Color(0xFF062348)

val AlabasterBackground = Color(0xFFF5F6F2)
val AlabasterSurface = Color(0xFFFFFFFF)
val AlabasterSurfaceVariant = Color(0xFFE7EBE5)
val AlabasterSurfaceContainer = Color(0xFFEEF1EB)
val InkOnSurface = Color(0xFF161D1E)
val SlateMutedOnSurfaceVariant = Color(0xFF4F5D61)
val StoneOutline = Color(0xFFC7D0CE)
val StoneOutlineVariant = Color(0xFFDDE3E1)

val CrimsonError = Color(0xFFC63832)
val CrimsonOnError = Color(0xFFFFFFFF)
val CrimsonErrorContainer = Color(0xFFFFDAD6)
val CrimsonOnErrorContainer = Color(0xFF410002)

// Dark Palette — Deep Blueprint Charcoal + Luminous Slate Cyan + Warm Safety Amber
val DarkSlateTealPrimary = Color(0xFF72CFE2)
val DarkSlateTealOnPrimary = Color(0xFF003640)
val DarkSlateTealContainer = Color(0xFF0D4553)
val DarkSlateTealOnContainer = Color(0xFFCDE9F0)

val DarkCopperAmberSecondary = Color(0xFFF6AD49)
val DarkCopperAmberOnSecondary = Color(0xFF452600)
val DarkCopperAmberContainer = Color(0xFF633900)
val DarkCopperAmberOnContainer = Color(0xFFFFE4C4)

val DarkBlueprintCobaltTertiary = Color(0xFF9AC2FF)
val DarkBlueprintCobaltOnTertiary = Color(0xFF002E63)
val DarkBlueprintCobaltContainer = Color(0xFF0C4384)
val DarkBlueprintCobaltOnContainer = Color(0xFFD7E6FF)

val DeepBlueprintBackground = Color(0xFF0E1518)
val DeepBlueprintSurface = Color(0xFF152024)
val DeepBlueprintSurfaceVariant = Color(0xFF213036)
val DeepBlueprintSurfaceContainer = Color(0xFF1A272C)
val DarkInkOnSurface = Color(0xFFEAF0F1)
val DarkMutedOnSurfaceVariant = Color(0xFF9FB0B5)
val DarkStoneOutline = Color(0xFF3E5056)
val DarkStoneOutlineVariant = Color(0xFF2B3B41)

val DarkCrimsonError = Color(0xFFFFB4AB)
val DarkCrimsonOnError = Color(0xFF690005)
val DarkCrimsonErrorContainer = Color(0xFF93000A)
val DarkCrimsonOnErrorContainer = Color(0xFFFFDAD6)

@Immutable
data class MaintenanceStatusColors(
    val emergency: Color,
    val emergencyContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val inProgress: Color,
    val inProgressContainer: Color,
    val operational: Color,
    val operationalContainer: Color,
    val neutral: Color,
    val neutralContainer: Color
)

val LightStatusColors = MaintenanceStatusColors(
    emergency = Color(0xFFC63832),
    emergencyContainer = Color(0xFFFDE8E6),
    warning = Color(0xFFC47408),
    warningContainer = Color(0xFFFEF3DC),
    inProgress = Color(0xFF1D63B8),
    inProgressContainer = Color(0xFFE3EEFF),
    operational = Color(0xFF177A57),
    operationalContainer = Color(0xFFDEF5EC),
    neutral = Color(0xFF526065),
    neutralContainer = Color(0xFFE8EDEC)
)

val DarkStatusColors = MaintenanceStatusColors(
    emergency = Color(0xFFFF8A80),
    emergencyContainer = Color(0xFF4A1513),
    warning = Color(0xFFFFC163),
    warningContainer = Color(0xFF472C04),
    inProgress = Color(0xFF8AB8FF),
    inProgressContainer = Color(0xFF102D54),
    operational = Color(0xFF63D7AC),
    operationalContainer = Color(0xFF0C3B2B),
    neutral = Color(0xFFAEBEC4),
    neutralContainer = Color(0xFF26353B)
)

val LocalStatusColors = staticCompositionLocalOf { LightStatusColors }

package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppLanguage
import com.example.i18n.LocalStrings
import com.example.i18n.stringsFor

private val LightColors = lightColorScheme(
    primary = SlateTealPrimary,
    onPrimary = SlateTealOnPrimary,
    primaryContainer = SlateTealContainer,
    onPrimaryContainer = SlateTealOnContainer,
    secondary = CopperAmberSecondary,
    onSecondary = CopperAmberOnSecondary,
    secondaryContainer = CopperAmberContainer,
    onSecondaryContainer = CopperAmberOnContainer,
    tertiary = BlueprintCobaltTertiary,
    onTertiary = BlueprintCobaltOnTertiary,
    tertiaryContainer = BlueprintCobaltContainer,
    onTertiaryContainer = BlueprintCobaltOnContainer,
    background = AlabasterBackground,
    onBackground = InkOnSurface,
    surface = AlabasterSurface,
    onSurface = InkOnSurface,
    surfaceVariant = AlabasterSurfaceVariant,
    onSurfaceVariant = SlateMutedOnSurfaceVariant,
    surfaceContainerLowest = AlabasterSurface,
    surfaceContainerLow = AlabasterBackground,
    surfaceContainer = AlabasterSurfaceContainer,
    surfaceContainerHigh = AlabasterSurfaceVariant,
    outline = StoneOutline,
    outlineVariant = StoneOutlineVariant,
    error = CrimsonError,
    onError = CrimsonOnError,
    errorContainer = CrimsonErrorContainer,
    onErrorContainer = CrimsonOnErrorContainer
)

private val DarkColors = darkColorScheme(
    primary = DarkSlateTealPrimary,
    onPrimary = DarkSlateTealOnPrimary,
    primaryContainer = DarkSlateTealContainer,
    onPrimaryContainer = DarkSlateTealOnContainer,
    secondary = DarkCopperAmberSecondary,
    onSecondary = DarkCopperAmberOnSecondary,
    secondaryContainer = DarkCopperAmberContainer,
    onSecondaryContainer = DarkCopperAmberOnContainer,
    tertiary = DarkBlueprintCobaltTertiary,
    onTertiary = DarkBlueprintCobaltOnTertiary,
    tertiaryContainer = DarkBlueprintCobaltContainer,
    onTertiaryContainer = DarkBlueprintCobaltOnContainer,
    background = DeepBlueprintBackground,
    onBackground = DarkInkOnSurface,
    surface = DeepBlueprintSurface,
    onSurface = DarkInkOnSurface,
    surfaceVariant = DeepBlueprintSurfaceVariant,
    onSurfaceVariant = DarkMutedOnSurfaceVariant,
    surfaceContainerLowest = DeepBlueprintBackground,
    surfaceContainerLow = DeepBlueprintSurface,
    surfaceContainer = DeepBlueprintSurfaceContainer,
    surfaceContainerHigh = DeepBlueprintSurfaceVariant,
    outline = DarkStoneOutline,
    outlineVariant = DarkStoneOutlineVariant,
    error = DarkCrimsonError,
    onError = DarkCrimsonOnError,
    errorContainer = DarkCrimsonErrorContainer,
    onErrorContainer = DarkCrimsonOnErrorContainer
)

private val QanaterShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun QanaterTheme(
    language: AppLanguage = AppLanguage.ENGLISH,
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val isArabic = language == AppLanguage.ARABIC
    val colorScheme = if (darkTheme) DarkColors else LightColors
    val statusColors = if (darkTheme) DarkStatusColors else LightStatusColors
    val layoutDirection = if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr

    CompositionLocalProvider(
        LocalLayoutDirection provides layoutDirection,
        LocalStatusColors provides statusColors,
        LocalAppLanguage provides language,
        LocalStrings provides stringsFor(language)
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = buildQanaterTypography(isArabic),
            shapes = QanaterShapes,
            content = content
        )
    }
}

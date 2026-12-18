package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class SyntaxColors(
    val keyword: Color,
    val stringLiteral: Color,
    val numberLiteral: Color,
    val comment: Color,
    val functionCall: Color,
    val editorBackground: Color,
    val gutterBackground: Color,
    val consoleBackground: Color,
)

private val DarkSyntaxColors = SyntaxColors(
    keyword = SyntaxKeywordDark,
    stringLiteral = SyntaxStringDark,
    numberLiteral = SyntaxNumberDark,
    comment = SyntaxCommentDark,
    functionCall = SyntaxFunctionDark,
    editorBackground = Color(0xFF090D14),
    gutterBackground = Color(0xFF0F1522),
    consoleBackground = Color(0xFF070A10),
)

private val LightSyntaxColors = SyntaxColors(
    keyword = SyntaxKeywordLight,
    stringLiteral = SyntaxStringLight,
    numberLiteral = SyntaxNumberLight,
    comment = SyntaxCommentLight,
    functionCall = SyntaxFunctionLight,
    editorBackground = Color(0xFFFFFFFF),
    gutterBackground = Color(0xFFF1F5F9),
    consoleBackground = Color(0xFF0F172A),
)

val LocalSyntaxColors = staticCompositionLocalOf { DarkSyntaxColors }

private val DarkColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = OnElectricCyan,
    primaryContainer = CyanContainer,
    onPrimaryContainer = OnCyanContainer,
    secondary = EmeraldPulse,
    onSecondary = OnEmeraldPulse,
    secondaryContainer = EmeraldContainer,
    onSecondaryContainer = OnEmeraldContainer,
    tertiary = AmberSpark,
    onTertiary = OnAmberSpark,
    tertiaryContainer = AmberContainer,
    onTertiaryContainer = OnAmberContainer,
    error = CoralError,
    onError = OnCoralError,
    errorContainer = CoralErrorContainer,
    onErrorContainer = OnCoralErrorContainer,
    background = ObsidianBackground,
    onBackground = FrostText,
    surface = MidnightSurface,
    onSurface = FrostText,
    surfaceVariant = GraphiteSurfaceVariant,
    onSurfaceVariant = MutedSlateText,
    surfaceContainerLowest = Color(0xFF070A10),
    surfaceContainerLow = Color(0xFF0F1420),
    surfaceContainer = MidnightSurface,
    surfaceContainerHigh = GraphiteSurfaceVariant,
    surfaceContainerHighest = ElevatedSlate,
    outline = HairlineOutline,
    outlineVariant = SubtleOutline,
)

private val LightColorScheme = lightColorScheme(
    primary = DeepCyanPrimary,
    onPrimary = Color.White,
    primaryContainer = LightCyanContainer,
    onPrimaryContainer = OnLightCyanContainer,
    secondary = DeepEmeraldSecondary,
    onSecondary = Color.White,
    secondaryContainer = LightEmeraldContainer,
    onSecondaryContainer = OnLightEmeraldContainer,
    tertiary = DeepAmberTertiary,
    onTertiary = Color.White,
    tertiaryContainer = LightAmberContainer,
    onTertiaryContainer = OnLightAmberContainer,
    error = DeepRedError,
    onError = Color.White,
    errorContainer = LightRedContainer,
    onErrorContainer = OnLightRedContainer,
    background = PaperCanvas,
    onBackground = InkText,
    surface = CrispWhiteSurface,
    onSurface = InkText,
    surfaceVariant = SoftSlateVariant,
    onSurfaceVariant = SlateSecondaryText,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF8FAFC),
    surfaceContainer = CrispWhiteSurface,
    surfaceContainerHigh = SoftSlateVariant,
    surfaceContainerHighest = Color(0xFFDDE6F3),
    outline = LightBorder,
    outlineVariant = Color(0xFFE2E8F0),
)

val CodePulseShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun CodePulseTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val syntaxColors = if (darkTheme) DarkSyntaxColors else LightSyntaxColors

    CompositionLocalProvider(LocalSyntaxColors provides syntaxColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = CodePulseTypography,
            shapes = CodePulseShapes,
            content = content,
        )
    }
}

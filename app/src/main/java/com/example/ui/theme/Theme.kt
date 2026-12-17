package com.example.ui.theme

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
data class PianoExtendedColors(
    val rightHandAccent: Color,
    val leftHandAccent: Color,
    val targetKey: Color,
    val nextKeyTint: Color,
    val nextKeyBorder: Color,
    val matchSuccess: Color,
    val mismatchError: Color,
    val whiteKeyIdle: Color,
    val whiteKeyBorder: Color,
    val blackKeyIdle: Color,
    val keybedFelt: Color,
    val beginnerBadge: Color,
    val intermediateBadge: Color,
    val advancedBadge: Color
)

val LocalPianoColors = staticCompositionLocalOf {
    PianoExtendedColors(
        rightHandAccent = AmberFlame,
        leftHandAccent = SkyStream,
        targetKey = AmberFlame,
        nextKeyTint = Color(0xFF2A241E),
        nextKeyBorder = SkyStream,
        matchSuccess = EmeraldHit,
        mismatchError = CoralWrong,
        whiteKeyIdle = Color(0xFFFAF9F5),
        whiteKeyBorder = Color(0xFF9E9B93),
        blackKeyIdle = Color(0xFF141519),
        keybedFelt = CrimsonFelt,
        beginnerBadge = EmeraldHit,
        intermediateBadge = AmberFlame,
        advancedBadge = CoralWrong
    )
}

private val ConcertDarkColorScheme = darkColorScheme(
    primary = AmberFlame,
    onPrimary = Color(0xFF140B02),
    primaryContainer = Color(0xFF3A240E),
    onPrimaryContainer = Color(0xFFFFE5C8),
    secondary = SkyStream,
    onSecondary = Color(0xFF061B26),
    secondaryContainer = Color(0xFF102A3A),
    onSecondaryContainer = Color(0xFFD0F0FF),
    tertiary = EmeraldHit,
    onTertiary = Color(0xFF042611),
    tertiaryContainer = Color(0xFF11351F),
    onTertiaryContainer = Color(0xFFBBF7D0),
    error = CoralWrong,
    onError = Color.White,
    errorContainer = Color(0xFF421417),
    onErrorContainer = Color(0xFFFFDAD9),
    background = EbonyBackground,
    onBackground = EbonyTextPrimary,
    surface = EbonySurface,
    onSurface = EbonyTextPrimary,
    surfaceVariant = EbonySurfaceElevated,
    onSurfaceVariant = EbonyTextSecondary,
    surfaceContainerHighest = EbonySurfaceHighest,
    outline = EbonyOutline
)

private val IvoryLightColorScheme = lightColorScheme(
    primary = AmberFlameDark,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFEDD5),
    onPrimaryContainer = Color(0xFF7C2D12),
    secondary = SkyStreamDark,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE0F2FE),
    onSecondaryContainer = Color(0xFF0C4A6E),
    tertiary = EmeraldHitDark,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFDCFCE7),
    onTertiaryContainer = Color(0xFF14532D),
    error = CoralWrongDark,
    onError = Color.White,
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D),
    background = IvoryBackground,
    onBackground = IvoryTextPrimary,
    surface = IvorySurface,
    onSurface = IvoryTextPrimary,
    surfaceVariant = IvorySurfaceElevated,
    onSurfaceVariant = IvoryTextSecondary,
    surfaceContainerHighest = IvorySurfaceHighest,
    outline = IvoryOutline
)

private val StudioShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun PianoCoachTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) ConcertDarkColorScheme else IvoryLightColorScheme
    val pianoColors = if (darkTheme) {
        PianoExtendedColors(
            rightHandAccent = AmberFlame,
            leftHandAccent = SkyStream,
            targetKey = AmberFlame,
            nextKeyTint = Color(0xFF28231D),
            nextKeyBorder = SkyStream,
            matchSuccess = EmeraldHit,
            mismatchError = CoralWrong,
            whiteKeyIdle = Color(0xFFFAF9F5),
            whiteKeyBorder = Color(0xFF9E9B93),
            blackKeyIdle = Color(0xFF141519),
            keybedFelt = CrimsonFelt,
            beginnerBadge = EmeraldHit,
            intermediateBadge = AmberFlame,
            advancedBadge = CoralWrong
        )
    } else {
        PianoExtendedColors(
            rightHandAccent = AmberFlameDark,
            leftHandAccent = SkyStreamDark,
            targetKey = AmberFlameDark,
            nextKeyTint = Color(0xFFFFF4E6),
            nextKeyBorder = SkyStreamDark,
            matchSuccess = EmeraldHitDark,
            mismatchError = CoralWrongDark,
            whiteKeyIdle = Color(0xFFFFFFFF),
            whiteKeyBorder = Color(0xFFACA79B),
            blackKeyIdle = Color(0xFF181A20),
            keybedFelt = CrimsonFelt,
            beginnerBadge = EmeraldHitDark,
            intermediateBadge = AmberFlameDark,
            advancedBadge = CoralWrongDark
        )
    }

    CompositionLocalProvider(LocalPianoColors provides pianoColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = StudioShapes,
            content = content
        )
    }
}

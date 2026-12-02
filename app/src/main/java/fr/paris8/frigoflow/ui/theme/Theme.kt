package fr.paris8.frigoflow.ui.theme

import androidx.compose.foundation.LocalOverscrollFactory
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

val Forest = Color(0xFF173F35)
val Apricot = Color(0xFFF2B381)
val Cream = Color(0xFFFAF7F0)

private val LightColorScheme =
    lightColorScheme(
        primary = Forest,
        onPrimary = Color.White,
        primaryContainer = Color(0xFFDCE9D8),
        onPrimaryContainer = Forest,
        secondary = Color(0xFF755032),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFF8DFC6),
        onSecondaryContainer = Color(0xFF49301D),
        tertiary = Color(0xFF58694D),
        background = Cream,
        onBackground = Color(0xFF202C25),
        surface = Cream,
        onSurface = Color(0xFF202C25),
        surfaceVariant = Color(0xFFECEDE3),
        onSurfaceVariant = Color(0xFF586359),
        surfaceContainerLowest = Color.White,
        surfaceContainerLow = Color(0xFFF4F1E8),
        surfaceContainer = Color(0xFFF0EDE4),
        surfaceContainerHigh = Color(0xFFECE9E0),
        surfaceContainerHighest = Color(0xFFE5E3D9),
        surfaceTint = Forest,
        outline = Color(0xFF798577),
        outlineVariant = Color(0xFFDCE1D5),
        error = Color(0xFFAA3E31),
        errorContainer = Color(0xFFF9DFD7),
    )
private val DarkColorScheme =
    darkColorScheme(
        primary = Color(0xFFB4D3B3),
        onPrimary = Forest,
        primaryContainer = Color(0xFF294F41),
        onPrimaryContainer = Color(0xFFDCE9D8),
        secondary = Apricot,
        onSecondary = Color(0xFF412B1D),
        secondaryContainer = Color(0xFF604630),
        onSecondaryContainer = Color(0xFFF8DFC6),
        background = Color(0xFF111D18),
        onBackground = Color(0xFFE5EBDF),
        surface = Color(0xFF111D18),
        onSurface = Color(0xFFE5EBDF),
        surfaceVariant = Color(0xFF2B3B30),
        onSurfaceVariant = Color(0xFFBAC6B8),
        surfaceContainerLowest = Color(0xFF17251D),
        surfaceContainerLow = Color(0xFF1C2D23),
        surfaceContainer = Color(0xFF25372B),
        surfaceContainerHigh = Color(0xFF2B3E32),
        surfaceContainerHighest = Color(0xFF34483B),
        surfaceTint = Color(0xFFB4D3B3),
        outlineVariant = Color(0xFF415245),
        error = Color(0xFFFFB4A5),
        errorContainer = Color(0xFF66362D),
    )

@Composable
fun FrigoFlowTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme =
        when {
            darkTheme -> DarkColorScheme
            else -> LightColorScheme
        }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes =
            Shapes(
                extraSmall = RoundedCornerShape(8.dp),
                small = RoundedCornerShape(12.dp),
                medium = RoundedCornerShape(20.dp),
                large = RoundedCornerShape(28.dp),
                extraLarge = RoundedCornerShape(32.dp),
            ),
        content = {
            CompositionLocalProvider(LocalOverscrollFactory provides null, content = content)
        },
    )
}

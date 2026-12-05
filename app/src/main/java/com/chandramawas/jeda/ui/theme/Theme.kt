package com.chandramawas.jeda.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Shapes
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Warm Eucalyptus & Sand tokens from DESIGN.md
object JedaPalette {
    // Light
    val Primary = Color(0xFF2F6B5E)
    val PrimaryPressed = Color(0xFF24544A)
    val OnPrimary = Color(0xFFFFFFFF)
    val Secondary = Color(0xFF5C6B64)
    val OnSecondary = Color(0xFFFFFFFF)
    val Surface = Color(0xFFF7F5F0)
    val SurfaceElevated = Color(0xFFFFFFFF)
    val SurfaceMuted = Color(0xFFEDEAE2)
    val Text = Color(0xFF1D2421)
    val TextMuted = Color(0xFF525C57)
    val Border = Color(0xFFDDD8CE)
    val OverlayScrim = Color(0xFF121F1B)

    val FrictionLow = Color(0xFF2F6B5E)
    val FrictionLowBg = Color(0xFFE6F0EC)
    val FrictionMedium = Color(0xFF9A6318)
    val FrictionMediumBg = Color(0xFFFBF2E1)
    val FrictionHigh = Color(0xFFA84E3B)
    val FrictionHighBg = Color(0xFFFAECE8)

    // Dark
    val DarkPrimary = Color(0xFF7EC4B2)
    val DarkPrimaryPressed = Color(0xFF97D2C3)
    val DarkOnPrimary = Color(0xFF111A17)
    val DarkSecondary = Color(0xFF97A69F)
    val DarkOnSecondary = Color(0xFF111A17)
    val DarkSurface = Color(0xFF121715)
    val DarkSurfaceElevated = Color(0xFF1A221F)
    val DarkSurfaceMuted = Color(0xFF232E2A)
    val DarkText = Color(0xFFEAE8E3)
    val DarkTextMuted = Color(0xFFA3ACA7)
    val DarkBorder = Color(0xFF2D3834)

    val DarkFrictionLow = Color(0xFF7EC4B2)
    val DarkFrictionLowBg = Color(0xFF182B25)
    val DarkFrictionMedium = Color(0xFFE6B86E)
    val DarkFrictionMediumBg = Color(0xFF2B2314)
    val DarkFrictionHigh = Color(0xFFE5988B)
    val DarkFrictionHighBg = Color(0xFF2E1B18)
}

@Immutable
data class JedaSemanticColors(
    val frictionLow: Color = JedaPalette.FrictionLow,
    val frictionLowBg: Color = JedaPalette.FrictionLowBg,
    val frictionMedium: Color = JedaPalette.FrictionMedium,
    val frictionMediumBg: Color = JedaPalette.FrictionMediumBg,
    val frictionHigh: Color = JedaPalette.FrictionHigh,
    val frictionHighBg: Color = JedaPalette.FrictionHighBg,
    val overlayScrim: Color = JedaPalette.OverlayScrim,
)

val LocalJedaColors = staticCompositionLocalOf { JedaSemanticColors() }

object JedaSpacing {
    val xs = 4.dp
    val sm = 8.dp
    val md = 16.dp
    val lg = 24.dp
    val xl = 32.dp
    val xxl = 48.dp
}

object JedaDimensions {
    val chartHeight = 180.dp
    val chartColumnWidth = 20.dp
    val chartColumnCornerRadius = 6.dp
    val chartLineThickness = 2.5.dp
    val heatmapCellHeight = 36.dp
    val heatmapLegendSize = 12.dp
}

private val LightColors = lightColorScheme(
    primary = JedaPalette.Primary,
    onPrimary = JedaPalette.OnPrimary,
    primaryContainer = JedaPalette.FrictionLowBg,
    onPrimaryContainer = JedaPalette.Primary,
    secondary = JedaPalette.Secondary,
    onSecondary = JedaPalette.OnSecondary,
    secondaryContainer = JedaPalette.SurfaceMuted,
    onSecondaryContainer = JedaPalette.Text,
    background = JedaPalette.Surface,
    onBackground = JedaPalette.Text,
    surface = JedaPalette.Surface,
    onSurface = JedaPalette.Text,
    surfaceVariant = JedaPalette.SurfaceMuted,
    onSurfaceVariant = JedaPalette.TextMuted,
    surfaceContainerLow = JedaPalette.SurfaceElevated,
    surfaceContainer = JedaPalette.SurfaceElevated,
    surfaceContainerHigh = JedaPalette.SurfaceMuted,
    outline = JedaPalette.Border,
    outlineVariant = JedaPalette.Border,
)

private val DarkColors = darkColorScheme(
    primary = JedaPalette.DarkPrimary,
    onPrimary = JedaPalette.DarkOnPrimary,
    primaryContainer = JedaPalette.DarkFrictionLowBg,
    onPrimaryContainer = JedaPalette.DarkPrimary,
    secondary = JedaPalette.DarkSecondary,
    onSecondary = JedaPalette.DarkOnSecondary,
    secondaryContainer = JedaPalette.DarkSurfaceMuted,
    onSecondaryContainer = JedaPalette.DarkText,
    background = JedaPalette.DarkSurface,
    onBackground = JedaPalette.DarkText,
    surface = JedaPalette.DarkSurface,
    onSurface = JedaPalette.DarkText,
    surfaceVariant = JedaPalette.DarkSurfaceMuted,
    onSurfaceVariant = JedaPalette.DarkTextMuted,
    surfaceContainerLow = JedaPalette.DarkSurfaceElevated,
    surfaceContainer = JedaPalette.DarkSurfaceElevated,
    surfaceContainerHigh = JedaPalette.DarkSurfaceMuted,
    outline = JedaPalette.DarkBorder,
    outlineVariant = JedaPalette.DarkBorder,
)

private val JedaShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

private val JedaTypography = Typography(
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.36).sp,
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 32.sp,
        fontFeatureSettings = "tnum",
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.2).sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 18.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 19.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 17.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 17.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    ),
)

@Composable
fun JedaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val semanticColors = if (darkTheme) {
        JedaSemanticColors(
            frictionLow = JedaPalette.DarkFrictionLow,
            frictionLowBg = JedaPalette.DarkFrictionLowBg,
            frictionMedium = JedaPalette.DarkFrictionMedium,
            frictionMediumBg = JedaPalette.DarkFrictionMediumBg,
            frictionHigh = JedaPalette.DarkFrictionHigh,
            frictionHighBg = JedaPalette.DarkFrictionHighBg,
            overlayScrim = JedaPalette.OverlayScrim,
        )
    } else {
        JedaSemanticColors()
    }

    CompositionLocalProvider(LocalJedaColors provides semanticColors) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColors else LightColors,
            shapes = JedaShapes,
            typography = JedaTypography,
            content = content,
        )
    }
}

@Composable
fun JedaCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        content = content,
    )
}

@Composable
fun JedaPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Button(
        onClick = onClick,
        modifier = modifier.heightIn(min = 48.dp),
        enabled = enabled,
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
        ),
        contentPadding = PaddingValues(horizontal = JedaSpacing.lg, vertical = JedaSpacing.sm),
    ) {
        Text(text = text, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun JedaSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = 48.dp),
        enabled = enabled,
        shape = CircleShape,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        colors = ButtonDefaults.outlinedButtonColors(
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
        contentPadding = PaddingValues(horizontal = JedaSpacing.lg, vertical = JedaSpacing.sm),
    ) {
        Text(text = text, style = MaterialTheme.typography.labelLarge)
    }
}

enum class JedaBadgeTone { LOW, MEDIUM, HIGH }

@Composable
fun JedaStatusBadge(
    text: String,
    tone: JedaBadgeTone,
    modifier: Modifier = Modifier,
) {
    val jedaColors = LocalJedaColors.current
    val (bg, fg) = when (tone) {
        JedaBadgeTone.LOW -> jedaColors.frictionLowBg to jedaColors.frictionLow
        JedaBadgeTone.MEDIUM -> jedaColors.frictionMediumBg to jedaColors.frictionMedium
        JedaBadgeTone.HIGH -> jedaColors.frictionHighBg to jedaColors.frictionHigh
    }
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = bg,
    ) {
        Text(
            text = text,
            color = fg,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(horizontal = JedaSpacing.sm, vertical = JedaSpacing.xs),
        )
    }
}

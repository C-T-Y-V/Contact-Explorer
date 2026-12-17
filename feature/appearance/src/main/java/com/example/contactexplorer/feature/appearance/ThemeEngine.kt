package com.example.contactexplorer.feature.appearance

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.contactexplorer.ThemeMode
import kotlin.math.absoluteValue

// ============================================================================
// Contact Explorer Architectural Design System & Multi-Preset Theme Engine
// ============================================================================

@Immutable
data class ExplorerSemanticColors(
    val callEmerald: Color,
    val onCallEmerald: Color,
    val recRuby: Color,
    val onRecRuby: Color,
    val holdSaffron: Color,
    val verifiedJade: Color,
    val glassDarkStart: Color,
    val glassDarkMid: Color,
    val glassDarkEnd: Color,
    val glassCard: Color,
    val glassBorder: Color,
    val avatarPairs: List<Pair<Color, Color>>
)

private val DarkAvatarPairs = listOf(
    Color(0xFF28354E) to Color(0xFFD6E4FF), // Royal Indigo
    Color(0xFF1A3B36) to Color(0xFFB7ECE1), // Heritage Jade
    Color(0xFF422C1F) to Color(0xFFF6D6BE), // Jaipur Terracotta
    Color(0xFF3E3219) to Color(0xFFF5DFAA), // Burnished Brass
    Color(0xFF38264A) to Color(0xFFE7D3FA), // Royal Plum
    Color(0xFF1D3A46) to Color(0xFFC2E9F7), // Peacock Blue
    Color(0xFF333A22) to Color(0xFFE2EAC3), // Olive Bronze
    Color(0xFF47232C) to Color(0xFFFAD0D8)  // Ruby Velvet
)

private val LightAvatarPairs = listOf(
    Color(0xFFDBE6F7) to Color(0xFF1C3559), // Royal Indigo
    Color(0xFFD2EFE9) to Color(0xFF104940), // Heritage Jade
    Color(0xFFF5DDD2) to Color(0xFF6B3221), // Jaipur Terracotta
    Color(0xFFF3E5C5) to Color(0xFF5D420B), // Burnished Brass
    Color(0xFFEBDDF7) to Color(0xFF4B246D), // Royal Plum
    Color(0xFFD4ECF5) to Color(0xFF144759), // Peacock Blue
    Color(0xFFE7EED2) to Color(0xFF3E4B18), // Olive Bronze
    Color(0xFFF7D9E0) to Color(0xFF6C1F2F)  // Ruby Velvet
)

private val DarkSemanticColors = ExplorerSemanticColors(
    callEmerald = Color(0xFF2FA36B),
    onCallEmerald = Color(0xFFFFFFFF),
    recRuby = Color(0xFFE85D6E),
    onRecRuby = Color(0xFFFFFFFF),
    holdSaffron = Color(0xFFE7A947),
    verifiedJade = Color(0xFF4CB5A5),
    glassDarkStart = Color(0xFF0E131D),
    glassDarkMid = Color(0xFF090C13),
    glassDarkEnd = Color(0xFF04060A),
    glassCard = Color(0xFF18202D),
    glassBorder = Color(0xFF30394A),
    avatarPairs = DarkAvatarPairs
)

private val LightSemanticColors = ExplorerSemanticColors(
    callEmerald = Color(0xFF1F8755),
    onCallEmerald = Color(0xFFFFFFFF),
    recRuby = Color(0xFFC93546),
    onRecRuby = Color(0xFFFFFFFF),
    holdSaffron = Color(0xFFB87414),
    verifiedJade = Color(0xFF1B7A6C),
    glassDarkStart = Color(0xFF0E131D),
    glassDarkMid = Color(0xFF090C13),
    glassDarkEnd = Color(0xFF04060A),
    glassCard = Color(0xFF18202D),
    glassBorder = Color(0xFF30394A),
    avatarPairs = LightAvatarPairs
)

val LocalExplorerSemanticColors = staticCompositionLocalOf { DarkSemanticColors }

val MaterialTheme.explorerColors: ExplorerSemanticColors
    @Composable
    @ReadOnlyComposable
    get() = LocalExplorerSemanticColors.current

fun ExplorerSemanticColors.avatarColorsFor(name: String): Pair<Color, Color> {
    if (avatarPairs.isEmpty()) return Color(0xFF1E3A5F) to Color.White
    val idx = (name.trim().lowercase().hashCode().absoluteValue) % avatarPairs.size
    return avatarPairs[idx]
}

val ExplorerTypography = Typography(
    headlineLarge = TextStyle(
        fontSize = 30.sp,
        lineHeight = 36.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.5).sp
    ),
    headlineMedium = TextStyle(
        fontSize = 24.sp,
        lineHeight = 30.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.2).sp
    ),
    headlineSmall = TextStyle(
        fontSize = 20.sp,
        lineHeight = 26.sp,
        fontWeight = FontWeight.SemiBold
    ),
    titleLarge = TextStyle(
        fontSize = 21.sp,
        lineHeight = 27.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.15).sp
    ),
    titleMedium = TextStyle(
        fontSize = 16.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.1.sp
    ),
    titleSmall = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.1.sp
    ),
    bodyLarge = TextStyle(
        fontSize = 16.sp,
        lineHeight = 23.sp,
        fontWeight = FontWeight.Normal
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Normal
    ),
    bodySmall = TextStyle(
        fontSize = 12.5.sp,
        lineHeight = 18.sp,
        fontWeight = FontWeight.Normal
    ),
    labelLarge = TextStyle(
        fontSize = 13.5.sp,
        lineHeight = 18.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.2.sp
    ),
    labelMedium = TextStyle(
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.25.sp
    ),
    labelSmall = TextStyle(
        fontSize = 11.sp,
        lineHeight = 14.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.35.sp
    )
)

val ExplorerShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

val RoyalHaveliColorScheme = darkColorScheme(
    primary = Color(0xFFD9B25F), // Burnished Jaipur gold
    onPrimary = Color(0xFF241A05),
    primaryContainer = Color(0xFF3A2E14), // Warm antique brass
    onPrimaryContainer = Color(0xFFF6E3AE),
    secondary = Color(0xFF4CB5A5), // Heritage peacock jade
    onSecondary = Color(0xFF03211D),
    secondaryContainer = Color(0xFF123833),
    onSecondaryContainer = Color(0xFFB8EDE4),
    tertiary = Color(0xFFD48B73), // Jaipur sandstone terracotta
    onTertiary = Color(0xFF2B120B),
    tertiaryContainer = Color(0xFF462218),
    onTertiaryContainer = Color(0xFFFAD8CD),
    background = Color(0xFF0D1016), // Carved night slate
    onBackground = Color(0xFFF4EFE6), // Warm alabaster
    surface = Color(0xFF131822),
    onSurface = Color(0xFFF1EBE0),
    surfaceVariant = Color(0xFF1B2230),
    onSurfaceVariant = Color(0xFFB5ADA0), // Muted warm sandstone
    surfaceContainerLowest = Color(0xFF0A0D12),
    surfaceContainerLow = Color(0xFF161C27),
    surfaceContainer = Color(0xFF1B2230),
    surfaceContainerHigh = Color(0xFF222A3A),
    surfaceContainerHighest = Color(0xFF2B3447),
    outline = Color(0xFF4A4336),
    outlineVariant = Color(0xFF2B303B)
)

val MarbleCourtyardColorScheme = lightColorScheme(
    primary = Color(0xFF1E3A5F), // Royal peacock indigo
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDCE7F5),
    onPrimaryContainer = Color(0xFF0E213A),
    secondary = Color(0xFFA67B2E), // Burnished antique brass
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFF5E6C8),
    onSecondaryContainer = Color(0xFF3A2806),
    tertiary = Color(0xFF8C4A3B), // Jaipur terracotta
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFF7DFD9),
    onTertiaryContainer = Color(0xFF3A160E),
    background = Color(0xFFFAF6EE), // Warm Udaipur marble ivory
    onBackground = Color(0xFF1C1915),
    surface = Color(0xFFFFFDF9),
    onSurface = Color(0xFF1E1B17),
    surfaceVariant = Color(0xFFF1EAE0),
    onSurfaceVariant = Color(0xFF635B50),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF5EFE4),
    surfaceContainer = Color(0xFFEFE8DA),
    surfaceContainerHigh = Color(0xFFE8DFCF),
    surfaceContainerHighest = Color(0xFFDFD4C2),
    outline = Color(0xFFC8BEAD),
    outlineVariant = Color(0xFFE5DDD0)
)

val PitchBlackColorScheme = darkColorScheme(
    primary = Color(0xFFFFFFFF), // High-contrast pure white primary
    onPrimary = Color(0xFF000000),
    primaryContainer = Color(0xFF242426), // Deep charcoal container
    onPrimaryContainer = Color(0xFFF4F4F5),
    secondary = Color(0xFFE4E4E7), // Sleek silver
    onSecondary = Color(0xFF000000),
    secondaryContainer = Color(0xFF27272A),
    onSecondaryContainer = Color(0xFFFFFFFF),
    tertiary = Color(0xFFA1A1AA), // Slate neutral
    onTertiary = Color(0xFF000000),
    tertiaryContainer = Color(0xFF18181B),
    onTertiaryContainer = Color(0xFFE4E4E7),
    background = Color(0xFF000000), // Pure #000000 OLED pitch black
    onBackground = Color(0xFFF4F4F5),
    surface = Color(0xFF000000), // Pure OLED black
    onSurface = Color(0xFFF4F4F5),
    surfaceVariant = Color(0xFF141416),
    onSurfaceVariant = Color(0xFFA1A1AA),
    surfaceContainerLowest = Color(0xFF000000),
    surfaceContainerLow = Color(0xFF0A0A0C),
    surfaceContainer = Color(0xFF121214),
    surfaceContainerHigh = Color(0xFF1A1A1D),
    surfaceContainerHighest = Color(0xFF242428),
    outline = Color(0xFF333338),
    outlineVariant = Color(0xFF1C1C1F)
)

val ObsidianNeonColorScheme = darkColorScheme(
    primary = Color(0xFF00D2FF), // Neon cyan rim glow
    onPrimary = Color(0xFF030A12),
    primaryContainer = Color(0xFF0C2B4D), // Translucent electric blue
    onPrimaryContainer = Color(0xFFBAE6FD),
    secondary = Color(0xFFFFB020), // Warm amber tab divider
    onSecondary = Color(0xFF2E1700),
    secondaryContainer = Color(0xFF4A2A04),
    onSecondaryContainer = Color(0xFFFDE68A),
    tertiary = Color(0xFF38E1FF), // Ice highlight
    onTertiary = Color(0xFF001F29),
    tertiaryContainer = Color(0xFF083344),
    onTertiaryContainer = Color(0xFFB5EFFF),
    background = Color(0xFF070B12), // Deep obsidian black
    onBackground = Color(0xFFF1F5F9),
    surface = Color(0xFF0E1626), // Midnight navy surface
    onSurface = Color(0xFFE2E8F0),
    surfaceVariant = Color(0xFF152238),
    onSurfaceVariant = Color(0xFF94A3B8),
    surfaceContainer = Color(0xFF111C2E),
    surfaceContainerHigh = Color(0xFF17253D),
    surfaceContainerHighest = Color(0xFF1E2F4D),
    outline = Color(0xFF1E385C),
    outlineVariant = Color(0xFF122035)
)

val MidnightEmeraldColorScheme = darkColorScheme(
    primary = Color(0xFF10B981), // Cyber emerald green
    onPrimary = Color(0xFF02170D),
    primaryContainer = Color(0xFF064E3B),
    onPrimaryContainer = Color(0xFFA7F3D0),
    secondary = Color(0xFF34D399), // Mint ice accent
    onSecondary = Color(0xFF022013),
    secondaryContainer = Color(0xFF065F46),
    onSecondaryContainer = Color(0xFFD1FAE5),
    tertiary = Color(0xFF6EE7B7),
    onTertiary = Color(0xFF012014),
    tertiaryContainer = Color(0xFF044331),
    onTertiaryContainer = Color(0xFFE6FFFA),
    background = Color(0xFF05100B), // Deep forest obsidian
    onBackground = Color(0xFFF0FDF4),
    surface = Color(0xFF091A13),
    onSurface = Color(0xFFE6F4EA),
    surfaceVariant = Color(0xFF0F261C),
    onSurfaceVariant = Color(0xFF86EFAC),
    surfaceContainer = Color(0xFF0E241B),
    surfaceContainerHigh = Color(0xFF143024),
    surfaceContainerHighest = Color(0xFF1B3D2F),
    outline = Color(0xFF1E513D),
    outlineVariant = Color(0xFF0F3224)
)

val SolarAmberColorScheme = darkColorScheme(
    primary = Color(0xFFF59E0B), // Radiant solar amber
    onPrimary = Color(0xFF261500),
    primaryContainer = Color(0xFF78350F),
    onPrimaryContainer = Color(0xFFFDE68A),
    secondary = Color(0xFFFB923C), // Sunset orange
    onSecondary = Color(0xFF2D1000),
    secondaryContainer = Color(0xFF7C2D12),
    onSecondaryContainer = Color(0xFFFFEDD5),
    tertiary = Color(0xFFFCD34D), // Honey gold
    onTertiary = Color(0xFF2E1700),
    tertiaryContainer = Color(0xFF451A03),
    onTertiaryContainer = Color(0xFFFEF3C7),
    background = Color(0xFF100B06), // Dark roasted carbon
    onBackground = Color(0xFFFFFBEB),
    surface = Color(0xFF191209),
    onSurface = Color(0xFFF5ECE0),
    surfaceVariant = Color(0xFF231A0F),
    onSurfaceVariant = Color(0xFFFCD34D),
    surfaceContainer = Color(0xFF21190D),
    surfaceContainerHigh = Color(0xFF2B2112),
    surfaceContainerHighest = Color(0xFF372B18),
    outline = Color(0xFF5A4423),
    outlineVariant = Color(0xFF382914)
)

val CyberVioletColorScheme = darkColorScheme(
    primary = Color(0xFFA855F7), // Electric amethyst
    onPrimary = Color(0xFF1C032F),
    primaryContainer = Color(0xFF3B0764),
    onPrimaryContainer = Color(0xFFE9D5FF),
    secondary = Color(0xFFEC4899), // Neon magenta
    onSecondary = Color(0xFF2E0217),
    secondaryContainer = Color(0xFF700D3E),
    onSecondaryContainer = Color(0xFFFCE7F3),
    tertiary = Color(0xFFC084FC),
    onTertiary = Color(0xFF1A002E),
    tertiaryContainer = Color(0xFF4A0E4E),
    onTertiaryContainer = Color(0xFFF3E8FF),
    background = Color(0xFF0C0816), // Deep void purple
    onBackground = Color(0xFFFAF5FF),
    surface = Color(0xFF130E22),
    onSurface = Color(0xFFF1EAFA),
    surfaceVariant = Color(0xFF1E1736),
    onSurfaceVariant = Color(0xFFD8B4FE),
    surfaceContainer = Color(0xFF1B1430),
    surfaceContainerHigh = Color(0xFF241C3E),
    surfaceContainerHighest = Color(0xFF2F2450),
    outline = Color(0xFF4C3672),
    outlineVariant = Color(0xFF2E1F47)
)

val CleanLightColorScheme = lightColorScheme(
    primary = Color(0xFF007A99), // Clean ocean slate
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD0F0FD),
    onPrimaryContainer = Color(0xFF001F28),
    secondary = Color(0xFFB45309), // Amber tab accent
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFEF3C7),
    onSecondaryContainer = Color(0xFF451A03),
    tertiary = Color(0xFF0284C7),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFE0F2FE),
    onTertiaryContainer = Color(0xFF082F49),
    background = Color(0xFFF8FAFC), // Pure daylight
    onBackground = Color(0xFF0F172A),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFF1F5F9),
    onSurfaceVariant = Color(0xFF475569),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF8FAFC),
    surfaceContainer = Color(0xFFF1F5F9),
    surfaceContainerHigh = Color(0xFFE2E8F0),
    surfaceContainerHighest = Color(0xFFCBD5E1),
    outline = Color(0xFFCBD5E1),
    outlineVariant = Color(0xFFE2E8F0)
)

object ThemeEngine {
    fun colorSchemeFor(mode: ThemeMode): ColorScheme = when (mode) {
        ThemeMode.ROYAL_HAVELI -> RoyalHaveliColorScheme
        ThemeMode.MARBLE_COURTYARD -> MarbleCourtyardColorScheme
        ThemeMode.OBSIDIAN_NEON -> ObsidianNeonColorScheme
        ThemeMode.PITCH_BLACK -> PitchBlackColorScheme
        ThemeMode.MIDNIGHT_EMERALD -> MidnightEmeraldColorScheme
        ThemeMode.SOLAR_AMBER -> SolarAmberColorScheme
        ThemeMode.CYBER_VIOLET -> CyberVioletColorScheme
        ThemeMode.CLEAN_LIGHT -> CleanLightColorScheme
    }
}

@Composable
fun ContactExplorerTheme(
    themeMode: ThemeMode = ThemeMode.ROYAL_HAVELI,
    content: @Composable () -> Unit
) {
    val colors = ThemeEngine.colorSchemeFor(themeMode)
    val semantics = if (themeMode.isDark) DarkSemanticColors else LightSemanticColors
    CompositionLocalProvider(LocalExplorerSemanticColors provides semantics) {
        MaterialTheme(
            colorScheme = colors,
            typography = ExplorerTypography,
            shapes = ExplorerShapes,
            content = content
        )
    }
}

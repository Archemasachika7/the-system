package com.thesystem.ui.theme

import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// ─────────────────────────────────────────────────────────────────────────────
// NEON COLOR TOKENS — The System design language
// ─────────────────────────────────────────────────────────────────────────────

object SystemColors {
    // Backgrounds — pitch black layered
    val Black        = Color(0xFF000000)
    val Surface1     = Color(0xFF050508)   // card background
    val Surface2     = Color(0xFF0A0A10)   // elevated card
    val GlassBorder  = Color(0x14FFFFFF)   // 8% white — glassmorphism stroke

    // Neon accents
    val NeonCyan     = Color(0xFF00D4FF)   // DSA, primary actions
    val NeonPurple   = Color(0xFFC084FC)   // AI / Gemma
    val NeonGreen    = Color(0xFF00FF88)   // Success / completed
    val NeonAmber    = Color(0xFFFBBF24)   // Civil / warnings
    val NeonOrange   = Color(0xFFF97316)   // YT lectures
    val NeonRed      = Color(0xFFFF4444)   // Penalties / danger

    // Text
    val TextPrimary   = Color(0xFFE8E8F0)
    val TextSecondary = Color(0xFF9090A0)
    val TextMuted     = Color(0xFF555565)

    // HP / XP bar colors
    val HpColor      = Color(0xFFFF4444)
    val XpColor      = Color(0xFFA855F7)
    val FocusColor   = Color(0xFF00FF88)
    val StreakColor   = Color(0xFF00D4FF)

    // Rank colors
    val RankF = Color(0xFF888780)
    val RankE = Color(0xFF5DCAA5)
    val RankD = Color(0xFF378ADD)
    val RankC = Color(0xFFA855F7)
    val RankB = Color(0xFFF97316)
    val RankA = Color(0xFFFF4444)
    val RankS = Color(0xFFFFD700)  // Gold
}

// ─────────────────────────────────────────────────────────────────────────────
// FONT FAMILIES
// Note: Add actual font files to res/font/ — or use Google Fonts API
// Orbitron: headers / titles (game feel)
// Rajdhani: body text (clean, readable)
// Share Tech Mono: system log / monospace data
// ─────────────────────────────────────────────────────────────────────────────

// Using system fonts as fallback until font files are added:
val OrbitronFamily = FontFamily.Default   // Replace with FontFamily(Font(R.font.orbitron_bold))
val RajdhaniFamily = FontFamily.Default   // Replace with FontFamily(Font(R.font.rajdhani_regular))
val MonoFamily     = FontFamily.Monospace // Replace with FontFamily(Font(R.font.share_tech_mono))

// ─────────────────────────────────────────────────────────────────────────────
// TYPOGRAPHY
// ─────────────────────────────────────────────────────────────────────────────

val SystemTypography = Typography(
    // Display — rank reveal, season title (Orbitron)
    displayLarge = TextStyle(
        fontFamily = OrbitronFamily,
        fontWeight = FontWeight.Black,
        fontSize = 32.sp,
        letterSpacing = 4.sp,
        color = SystemColors.TextPrimary
    ),
    // Screen title (Orbitron)
    headlineLarge = TextStyle(
        fontFamily = OrbitronFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        letterSpacing = 3.sp,
        color = SystemColors.NeonCyan
    ),
    headlineMedium = TextStyle(
        fontFamily = OrbitronFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 14.sp,
        letterSpacing = 2.sp,
        color = SystemColors.TextPrimary
    ),
    // Section headers
    titleLarge = TextStyle(
        fontFamily = OrbitronFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 12.sp,
        letterSpacing = 3.sp,
        color = SystemColors.NeonCyan
    ),
    titleMedium = TextStyle(
        fontFamily = RajdhaniFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        color = SystemColors.TextPrimary
    ),
    titleSmall = TextStyle(
        fontFamily = RajdhaniFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        color = SystemColors.TextPrimary
    ),
    // Body
    bodyLarge = TextStyle(
        fontFamily = RajdhaniFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        color = SystemColors.TextPrimary
    ),
    bodyMedium = TextStyle(
        fontFamily = RajdhaniFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        color = SystemColors.TextSecondary
    ),
    bodySmall = TextStyle(
        fontFamily = RajdhaniFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 11.sp,
        color = SystemColors.TextMuted
    ),
    // Mono — system log entries, timestamps, stat values
    labelLarge = TextStyle(
        fontFamily = MonoFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 11.sp,
        letterSpacing = 1.sp,
        color = SystemColors.TextSecondary
    ),
    labelSmall = TextStyle(
        fontFamily = MonoFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 9.sp,
        letterSpacing = 1.sp,
        color = SystemColors.TextMuted
    )
)

// ─────────────────────────────────────────────────────────────────────────────
// DARK COLOR SCHEME — dark mode exclusive, no light variant
// ─────────────────────────────────────────────────────────────────────────────

private val DarkColorScheme = darkColorScheme(
    primary           = SystemColors.NeonCyan,
    onPrimary         = SystemColors.Black,
    primaryContainer  = Color(0xFF001A20),
    onPrimaryContainer= SystemColors.NeonCyan,

    secondary         = SystemColors.NeonPurple,
    onSecondary       = SystemColors.Black,
    secondaryContainer= Color(0xFF1A0020),
    onSecondaryContainer= SystemColors.NeonPurple,

    tertiary          = SystemColors.NeonGreen,
    onTertiary        = SystemColors.Black,

    background        = SystemColors.Black,
    onBackground      = SystemColors.TextPrimary,

    surface           = SystemColors.Surface1,
    onSurface         = SystemColors.TextPrimary,
    surfaceVariant    = SystemColors.Surface2,
    onSurfaceVariant  = SystemColors.TextSecondary,

    error             = SystemColors.NeonRed,
    onError           = SystemColors.Black,

    outline           = SystemColors.GlassBorder,
    outlineVariant    = Color(0x0AFFFFFF)
)

// ─────────────────────────────────────────────────────────────────────────────
// THEME COMPOSABLE
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun SystemTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkColorScheme,
        typography = SystemTypography,
        content = content
    )
}

// ─────────────────────────────────────────────────────────────────────────────
// TRACK COLOR HELPER
// ─────────────────────────────────────────────────────────────────────────────

fun trackColor(type: com.thesystem.core.data.local.entities.SkillTrackType): Color =
    when (type) {
        com.thesystem.core.data.local.entities.SkillTrackType.DSA     -> SystemColors.NeonCyan
        com.thesystem.core.data.local.entities.SkillTrackType.ML      -> SystemColors.NeonPurple
        com.thesystem.core.data.local.entities.SkillTrackType.CIVIL   -> SystemColors.NeonAmber
        com.thesystem.core.data.local.entities.SkillTrackType.YT      -> SystemColors.NeonOrange
        com.thesystem.core.data.local.entities.SkillTrackType.PROJECT -> SystemColors.NeonGreen
        com.thesystem.core.data.local.entities.SkillTrackType.CUSTOM  -> SystemColors.TextSecondary
    }

fun rankColor(rank: com.thesystem.core.data.local.entities.HunterRank): Color =
    when (rank) {
        com.thesystem.core.data.local.entities.HunterRank.F -> SystemColors.RankF
        com.thesystem.core.data.local.entities.HunterRank.E -> SystemColors.RankE
        com.thesystem.core.data.local.entities.HunterRank.D -> SystemColors.RankD
        com.thesystem.core.data.local.entities.HunterRank.C -> SystemColors.RankC
        com.thesystem.core.data.local.entities.HunterRank.B -> SystemColors.RankB
        com.thesystem.core.data.local.entities.HunterRank.A -> SystemColors.RankA
        com.thesystem.core.data.local.entities.HunterRank.S -> SystemColors.RankS
    }

package iq.ampiri.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object AmpiriColors {
    val NavyDeep = Color(0xFF0B1D3A)
    val NavyDark = Color(0xFF071326)
    val NavyCard = Color(0xFF132A4F)
    val NavyElevated = Color(0xFF1B3A6B)

    val ElectricYellow = Color(0xFFFFD600)
    val ElectricYellowPressed = Color(0xFFF5C400)
    val YellowSoftBg = Color(0xFFFFF8D1)
    val YellowBorder = Color(0xFFF0C400)

    val BgCanvas = Color(0xFFF3F6FB)
    val CardWhite = Color(0xFFFFFFFF)
    val BorderLight = Color(0xFFE1E8F2)
    val DividerLight = Color(0xFFEBF0F7)

    val TextPrimary = Color(0xFF0D1B2A)
    val TextSecondary = Color(0xFF54647B)
    val TextMuted = Color(0xFF7D8DA3)
    val TextOnNavy = Color(0xFFF8FAFC)
    val TextOnNavyMuted = Color(0xFFA9BCD6)

    val StatusPaid = Color(0xFF059669)
    val StatusPaidBg = Color(0xFFD1FAE5)
    val StatusPartial = Color(0xFFD97706)
    val StatusPartialBg = Color(0xFFFEF3C7)
    val StatusUnpaid = Color(0xFFDC2626)
    val StatusUnpaidBg = Color(0xFFFEE2E2)
    val StatusInfo = Color(0xFF2563EB)
    val StatusInfoBg = Color(0xFFDBEAFE)
    val WhatsAppGreen = Color(0xFF16A34A)
}

private val AmpiriColorScheme = lightColorScheme(
    primary = AmpiriColors.NavyDeep,
    onPrimary = Color.White,
    primaryContainer = AmpiriColors.NavyElevated,
    onPrimaryContainer = Color.White,
    secondary = AmpiriColors.ElectricYellow,
    onSecondary = AmpiriColors.NavyDeep,
    secondaryContainer = AmpiriColors.YellowSoftBg,
    onSecondaryContainer = AmpiriColors.NavyDeep,
    background = AmpiriColors.BgCanvas,
    onBackground = AmpiriColors.TextPrimary,
    surface = AmpiriColors.CardWhite,
    onSurface = AmpiriColors.TextPrimary,
    surfaceVariant = Color(0xFFE9EFF7),
    onSurfaceVariant = AmpiriColors.TextSecondary,
    outline = AmpiriColors.BorderLight,
    error = AmpiriColors.StatusUnpaid,
    onError = Color.White
)

private val AmpiriTypography = Typography(
    headlineLarge = TextStyle(
        fontSize = 28.sp,
        lineHeight = 36.sp,
        fontWeight = FontWeight.ExtraBold
    ),
    headlineMedium = TextStyle(
        fontSize = 22.sp,
        lineHeight = 30.sp,
        fontWeight = FontWeight.Bold
    ),
    titleLarge = TextStyle(
        fontSize = 18.sp,
        lineHeight = 26.sp,
        fontWeight = FontWeight.Bold
    ),
    titleMedium = TextStyle(
        fontSize = 15.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.Bold
    ),
    bodyLarge = TextStyle(
        fontSize = 15.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.Normal
    ),
    bodyMedium = TextStyle(
        fontSize = 13.sp,
        lineHeight = 19.sp,
        fontWeight = FontWeight.Normal
    ),
    labelLarge = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Bold
    ),
    labelMedium = TextStyle(
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.SemiBold
    ),
    labelSmall = TextStyle(
        fontSize = 11.sp,
        lineHeight = 14.sp,
        fontWeight = FontWeight.Medium
    )
)

@Composable
fun AmpiriTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AmpiriColorScheme,
        typography = AmpiriTypography,
        content = content
    )
}

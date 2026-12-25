package dev.badalab.airside.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.badalab.airside.R

internal val PretendardFamily = FontFamily(
    Font(R.font.pretendard_regular, FontWeight.Normal),
    Font(R.font.pretendard_medium, FontWeight.Medium),
    Font(R.font.pretendard_bold, FontWeight.SemiBold),
    Font(R.font.pretendard_bold, FontWeight.Bold),
)

internal val PretendardJpFamily = FontFamily(
    Font(R.font.pretendard_jp, FontWeight.Normal),
    Font(R.font.pretendard_jp, FontWeight.Medium),
    Font(R.font.pretendard_jp_bold, FontWeight.SemiBold),
    Font(R.font.pretendard_jp_bold, FontWeight.Bold),
)

internal val WantedSansFamily = FontFamily(
    Font(R.font.wanted_sans_medium, FontWeight.Normal),
    Font(R.font.wanted_sans_medium, FontWeight.Medium),
    Font(R.font.wanted_sans_bold, FontWeight.SemiBold),
    Font(R.font.wanted_sans_bold, FontWeight.Bold),
)

private val OneUiLight = lightColorScheme(
    primary = Color(0xFF0381FE),
    onPrimary = Color.White,
    background = Color(0xFFF6F6F6),
    onBackground = Color(0xFF010101),
    surface = Color.White,
    onSurface = Color(0xFF010101),
    surfaceVariant = Color(0xFFEDEDED),
    onSurfaceVariant = Color(0xFF7A7A7A),
    error = Color(0xFFE12D2D),
    outline = Color(0xFFC9C9C9),
)

private val OneUiDark = darkColorScheme(
    primary = Color(0xFF409CFF),
    onPrimary = Color.White,
    background = Color(0xFF0E0E0E),
    onBackground = Color(0xFFFAFAFA),
    surface = Color(0xFF1C1C1C),
    onSurface = Color(0xFFFAFAFA),
    surfaceVariant = Color(0xFF2B2B2B),
    onSurfaceVariant = Color(0xFFAAAAAA),
    error = Color(0xFFFF6C6C),
    outline = Color(0xFF4A4A4A),
)

private fun buildAirsideTypography(fontFamily: FontFamily): Typography {
    val base = Typography()
    return Typography(
        displayLarge = base.displayLarge.copy(fontFamily = fontFamily),
        displayMedium = base.displayMedium.copy(fontFamily = fontFamily),
        displaySmall = TextStyle(fontFamily = fontFamily, fontSize = 30.sp, fontWeight = FontWeight.Normal),
        headlineLarge = base.headlineLarge.copy(fontFamily = fontFamily),
        headlineMedium = base.headlineMedium.copy(fontFamily = fontFamily),
        headlineSmall = base.headlineSmall.copy(fontFamily = fontFamily),
        titleLarge = TextStyle(fontFamily = fontFamily, fontSize = 19.sp, fontWeight = FontWeight.Normal),
        titleMedium = TextStyle(fontFamily = fontFamily, fontSize = 20.sp, fontWeight = FontWeight.Medium),
        titleSmall = base.titleSmall.copy(fontFamily = fontFamily),
        bodyLarge = TextStyle(fontFamily = fontFamily, fontSize = 18.sp, fontWeight = FontWeight.Normal),
        bodyMedium = TextStyle(fontFamily = fontFamily, fontSize = 16.sp, fontWeight = FontWeight.Normal),
        bodySmall = TextStyle(fontFamily = fontFamily, fontSize = 13.sp, fontWeight = FontWeight.Normal),
        labelLarge = TextStyle(fontFamily = fontFamily, fontSize = 17.sp, fontWeight = FontWeight.Normal),
        labelMedium = TextStyle(fontFamily = fontFamily, fontSize = 14.sp, fontWeight = FontWeight.Medium),
        labelSmall = TextStyle(fontFamily = fontFamily, fontSize = 12.sp, fontWeight = FontWeight.Normal),
    )
}

private val OneUiShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
)

@Composable
fun AirsideTheme(content: @Composable () -> Unit) {
    val isJapanese = LocalConfiguration.current.locales[0]?.language == "ja"
    val typography = remember(isJapanese) {
        buildAirsideTypography(if (isJapanese) PretendardJpFamily else PretendardFamily)
    }
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) OneUiDark else OneUiLight,
        shapes = OneUiShapes,
        typography = typography,
        content = content,
    )
}

package com.cheffoodie.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.shape.RoundedCornerShape

/**
 * 暖食系设计 token —— 唯一真相来源。
 * 改这里，全 App 的颜色、圆角、字号同步变化。
 */
object Tokens {
    // 底色层
    val Cream = Color(0xFFFFF8F1)        // 全局背景
    val Surface = Color(0xFFFFFFFF)      // 卡片
    val SurfaceWarm = Color(0xFFFDF0E5)  // 次级填充 / 输入框
    val SurfaceDeep = Color(0xFFF7E4D4)  // 更深的暖底

    // 主色
    val Tomato = Color(0xFFE4572E)
    val TomatoDeep = Color(0xFFC13F1B)
    val Caramel = Color(0xFFF2994A)
    val Amber = Color(0xFFF6C453)

    // 文字
    val Ink = Color(0xFF2B1D16)          // 主文字
    val InkSoft = Color(0xFF6B5548)      // 次文字
    val InkFaint = Color(0xFFA28C7D)     // 提示 / 占位

    // 语义
    val Line = Color(0xFFF1E1D3)         // 分隔线 / 描边
    val Green = Color(0xFF3F8F5B)        // 接单 / 成功
    val GreenSoft = Color(0xFFE9F3EC)
    val Red = Color(0xFFC0392B)          // 拒单 / 错误
    val RedSoft = Color(0xFFFBEAE7)
    val Gold = Color(0xFFB98900)

    // 圆角
    val RCard = 22.dp
    val RBtn = 16.dp
    val RChip = 13.dp
    val RSheet = 28.dp
    val RPill = 100.dp

    // 阴影
    val Shadow = Color(0x142B1D16)
}

val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(13.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

private val zh = androidx.compose.ui.text.font.FontFamily.Default

val AppTypography = Typography(
    displayLarge = TextStyle(fontFamily = zh, fontSize = 34.sp, lineHeight = 42.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.4).sp),
    displayMedium = TextStyle(fontFamily = zh, fontSize = 28.sp, lineHeight = 36.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.3).sp),
    headlineMedium = TextStyle(fontFamily = zh, fontSize = 23.sp, lineHeight = 31.sp, fontWeight = FontWeight.SemiBold),
    headlineSmall = TextStyle(fontFamily = zh, fontSize = 19.sp, lineHeight = 26.sp, fontWeight = FontWeight.SemiBold),
    titleMedium = TextStyle(fontFamily = zh, fontSize = 16.5.sp, lineHeight = 23.sp, fontWeight = FontWeight.SemiBold),
    titleSmall = TextStyle(fontFamily = zh, fontSize = 15.sp, lineHeight = 21.sp, fontWeight = FontWeight.Medium),
    bodyLarge = TextStyle(fontFamily = zh, fontSize = 15.5.sp, lineHeight = 23.sp),
    bodyMedium = TextStyle(fontFamily = zh, fontSize = 14.sp, lineHeight = 21.sp),
    bodySmall = TextStyle(fontFamily = zh, fontSize = 12.5.sp, lineHeight = 18.sp),
    labelLarge = TextStyle(fontFamily = zh, fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold),
    labelMedium = TextStyle(fontFamily = zh, fontSize = 12.5.sp, lineHeight = 17.sp, fontWeight = FontWeight.Medium),
    labelSmall = TextStyle(fontFamily = zh, fontSize = 11.sp, lineHeight = 15.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.2.sp)
)

private val AppColors = lightColorScheme(
    primary = Tokens.Tomato,
    onPrimary = Color.White,
    primaryContainer = Tokens.SurfaceDeep,
    onPrimaryContainer = Tokens.TomatoDeep,
    secondary = Tokens.Caramel,
    onSecondary = Color.White,
    background = Tokens.Cream,
    onBackground = Tokens.Ink,
    surface = Tokens.Surface,
    onSurface = Tokens.Ink,
    surfaceVariant = Tokens.SurfaceWarm,
    onSurfaceVariant = Tokens.InkSoft,
    outline = Tokens.Line,
    outlineVariant = Tokens.Line,
    error = Tokens.Red,
    onError = Color.White
)

@Composable
fun ChefFoodieTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AppColors,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}

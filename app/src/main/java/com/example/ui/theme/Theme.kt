package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.config.LocalAppStrings
import com.example.config.stringsFor
import com.example.model.AppLanguage
import com.example.model.ThemeMode

data class GitiSemanticColors(
    val success: Color,
    val warning: Color,
    val info: Color,
    val isDark: Boolean
)

val LocalSemanticColors = staticCompositionLocalOf {
    GitiSemanticColors(
        success = AppColors.SuccessDark,
        warning = AppColors.WarningDark,
        info = AppColors.InfoDark,
        isDark = true
    )
}

private val GitiShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun GitiAppTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    language: AppLanguage = AppLanguage.AR,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val colorScheme = if (useDark) GitiDarkColorScheme else GitiLightColorScheme
    val semanticColors = if (useDark) {
        GitiSemanticColors(
            success = AppColors.SuccessDark,
            warning = AppColors.WarningDark,
            info = AppColors.InfoDark,
            isDark = true
        )
    } else {
        GitiSemanticColors(
            success = AppColors.SuccessLight,
            warning = AppColors.WarningLight,
            info = AppColors.InfoLight,
            isDark = false
        )
    }
    val layoutDirection = if (language == AppLanguage.AR) LayoutDirection.Rtl else LayoutDirection.Ltr
    val typography = buildAppTypography(language)
    val strings = stringsFor(language)

    CompositionLocalProvider(
        LocalLayoutDirection provides layoutDirection,
        LocalSemanticColors provides semanticColors,
        LocalAppStrings provides strings
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = GitiShapes,
            content = content
        )
    }
}

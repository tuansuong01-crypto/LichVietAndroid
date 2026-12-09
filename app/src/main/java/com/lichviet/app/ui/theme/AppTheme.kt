package com.lichviet.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import com.lichviet.app.core.LunarCalendar
import java.time.LocalDate

data class SeasonalThemeSpec(
    val id: String,
    val title: String,
    val motif: String,
    val headerStart: Color,
    val headerEnd: Color,
    val accent: Color,
    val softBg: Color,
    val pageBg: Color
)

object ThemeCatalog {
    val themes = listOf(
        SeasonalThemeSpec("tet", "Tết Nguyên Đán", "🧧", Color(0xFF991B1B), Color(0xFFD97706), Color(0xFFC81E1E), Color(0xFFFEF2F2), Color(0xFFFFF7F5)),
        SeasonalThemeSpec("spring", "Mùa Xuân", "🌸", Color(0xFF047857), Color(0xFF10B981), Color(0xFF059669), Color(0xFFECFDF5), Color(0xFFF2FBF6)),
        SeasonalThemeSpec("summer", "Mùa Hạ", "☀️", Color(0xFF0369A1), Color(0xFF06B6D4), Color(0xFF0284C7), Color(0xFFE0F2FE), Color(0xFFF0F9FF)),
        SeasonalThemeSpec("autumn", "Mùa Thu / Trung Thu", "🥮", Color(0xFFB45309), Color(0xFFF59E0B), Color(0xFFD97706), Color(0xFFFEF3C7), Color(0xFFFFFAF0)),
        SeasonalThemeSpec("national", "Quốc Khánh 2/9", "🇻🇳", Color(0xFFB91C1C), Color(0xFFEF4444), Color(0xFFDC2626), Color(0xFFFEE2E2), Color(0xFFFFF5F5)),
        SeasonalThemeSpec("winter", "Mùa Đông", "❄️", Color(0xFF1E293B), Color(0xFF475569), Color(0xFF334155), Color(0xFFE2E8F0), Color(0xFFF1F5F9)),
        SeasonalThemeSpec("christmas", "Giáng Sinh", "🎄", Color(0xFF14532D), Color(0xFFB91C1C), Color(0xFF15803D), Color(0xFFDCFCE7), Color(0xFFF3F7F4))
    )

    fun resolve(prefId: String, date: LocalDate): SeasonalThemeSpec {
        if (prefId != "auto") {
            return themes.firstOrNull { it.id == prefId } ?: themes.first()
        }
        val lunar = LunarCalendar.solarToLunar(date)
        val m = date.monthValue
        val d = date.dayOfMonth
        val autoId = when {
            (lunar.month == 12 && lunar.day >= 20) || (lunar.month == 1 && lunar.day <= 15) -> "tet"
            lunar.month == 8 && lunar.day in 10..18 -> "autumn"
            m == 9 && d in 1..4 -> "national"
            m == 12 && d in 15..26 -> "christmas"
            m in 2..4 -> "spring"
            m in 5..7 -> "summer"
            m in 8..10 -> "autumn"
            else -> "winter"
        }
        return themes.first { it.id == autoId }
    }
}

@Composable
fun LichVietTheme(
    spec: SeasonalThemeSpec,
    darkModePref: String,
    largeText: Boolean,
    content: @Composable () -> Unit
) {
    val isDark = when (darkModePref) {
        "dark" -> true
        "light" -> false
        else -> isSystemInDarkTheme()
    }
    val scheme = if (isDark) {
        darkColorScheme(
            primary = spec.accent,
            onPrimary = Color.White,
            primaryContainer = Color(0xFF1E293B),
            background = Color(0xFF0F172A),
            surface = Color(0xFF1E293B),
            onSurface = Color(0xFFF1F5F9),
            onBackground = Color(0xFFF1F5F9)
        )
    } else {
        lightColorScheme(
            primary = spec.accent,
            onPrimary = Color.White,
            primaryContainer = spec.softBg,
            background = spec.pageBg,
            surface = Color.White,
            onSurface = Color(0xFF0F172A),
            onBackground = Color(0xFF0F172A)
        )
    }

    val currentDensity = LocalDensity.current
    val scaledDensity = Density(
        density = currentDensity.density,
        fontScale = currentDensity.fontScale * (if (largeText) 1.18f else 1.0f)
    )

    CompositionLocalProvider(LocalDensity provides scaledDensity) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}

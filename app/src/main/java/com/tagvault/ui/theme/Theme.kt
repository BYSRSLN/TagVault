package com.tagvault.ui.theme

import android.content.Context
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// iOS-style color palette
val iOSBackground = Color(0xFFF2F2F7)
val iOSSurface = Color(0xFFFFFFFF)
val iOSPrimary = Color(0xFF007AFF)
val iOSSecondary = Color(0xFF5856D6)
val iOSTextPrimary = Color(0xFF1C1C1E)
val iOSTextSecondary = Color(0xFF8E8E93)
val iOSTextTertiary = Color(0xFFC7C7CC)
val iOSSeparator = Color(0xFFE5E5EA)
val iOSRed = Color(0xFFFF3B30)
val iOSOrange = Color(0xFFFF9500)
val iOSGreen = Color(0xFF34C759)
val iOSTeal = Color(0xFF5AC8FA)
val iOSFillSecondary = Color(0x78787880)
val GraphActressNode = Color(0xFFFF6B8A)
val GraphTagNode = Color(0xFF5856D6)
val GraphEdgeDefault = Color(0x33000000)
val GraphEdgeHighlight = Color(0xFF007AFF)
val GraphNodeHighlight = Color(0xFFFFD60A)

// Light scheme
private val TagVaultLightColorScheme = lightColorScheme(
    primary = iOSPrimary,
    onPrimary = iOSSurface,
    secondary = iOSSecondary,
    background = iOSBackground,
    surface = iOSSurface,
    onBackground = iOSTextPrimary,
    onSurface = iOSTextPrimary,
    outline = iOSSeparator,
    error = iOSRed,
    tertiary = iOSOrange,
    onTertiary = iOSSurface,
    primaryContainer = iOSPrimary.copy(alpha = 0.12f),
    surfaceVariant = Color(0xFFF0F0F5)
)

// Dark scheme
private val TagVaultDarkColorScheme = darkColorScheme(
    primary = Color(0xFF0A84FF),
    onPrimary = Color(0xFF000000),
    secondary = Color(0xFF5E5CE6),
    background = Color(0xFF1C1C1E),
    surface = Color(0xFF2C2C2E),
    onBackground = Color(0xFFF2F2F7),
    onSurface = Color(0xFFF2F2F7),
    outline = Color(0xFF48484A),
    error = Color(0xFFFF453A),
    tertiary = Color(0xFFFF9F0A),
    onTertiary = Color(0xFF000000),
    primaryContainer = Color(0xFF0A84FF).copy(alpha = 0.2f),
    surfaceVariant = Color(0xFF3A3A3C)
)

// iOS typography
val iOSLargeTitle = TextStyle(fontWeight = FontWeight.Bold, fontSize = 34.sp, lineHeight = 41.sp, letterSpacing = 0.37.sp)
val iOSTitle1 = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 28.sp, lineHeight = 34.sp)
val iOSTitle2 = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 22.sp, lineHeight = 28.sp)
val iOSTitle3 = TextStyle(fontWeight = FontWeight.Medium, fontSize = 20.sp, lineHeight = 25.sp)
val iOSHeadline = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 17.sp, lineHeight = 22.sp)
val iOSBody = TextStyle(fontWeight = FontWeight.Normal, fontSize = 17.sp, lineHeight = 22.sp)
val iOSCallout = TextStyle(fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 21.sp)
val iOSSubhead = TextStyle(fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 20.sp)
val iOSFootnote = TextStyle(fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 18.sp)
val iOSCaption1 = TextStyle(fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 16.sp)
val iOSCaption2 = TextStyle(fontWeight = FontWeight.Normal, fontSize = 11.sp, lineHeight = 13.sp)

val TagVaultTypography = Typography(
    displayLarge = iOSLargeTitle,
    headlineLarge = iOSTitle2,
    headlineMedium = iOSTitle3,
    headlineSmall = iOSHeadline,
    bodyLarge = iOSBody,
    bodyMedium = iOSCallout,
    bodySmall = iOSSubhead,
    labelLarge = iOSFootnote
)

object ThemePrefs {
    private const val PREFS_NAME = "tagvault_prefs"
    private const val KEY_DARK_MODE = "dark_mode"

    var isDarkMode by mutableStateOf(false)
        private set

    fun init(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        isDarkMode = prefs.getBoolean(KEY_DARK_MODE, false)
    }

    fun toggle(context: Context) {
        isDarkMode = !isDarkMode
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_DARK_MODE, isDarkMode).apply()
    }
}

@Composable
fun TagVaultTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (ThemePrefs.isDarkMode) TagVaultDarkColorScheme else TagVaultLightColorScheme,
        typography = TagVaultTypography,
        content = content
    )
}

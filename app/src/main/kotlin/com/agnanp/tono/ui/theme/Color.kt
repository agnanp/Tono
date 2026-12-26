package com.agnanp.tono.ui.theme

import androidx.compose.ui.graphics.Color
import com.agnanp.tono.ai.MemoCategory
import com.agnanp.tono.ai.UrgencyBand

// Brand Core — Acoustic Slate & Signal Cobalt
val PrimaryLight = Color(0xFF1D4ED8)
val OnPrimaryLight = Color(0xFFFFFFFF)
val PrimaryContainerLight = Color(0xFFDBEAFE)
val OnPrimaryContainerLight = Color(0xFF1E3A8A)

val SecondaryLight = Color(0xFF0F766E)
val OnSecondaryLight = Color(0xFFFFFFFF)
val SecondaryContainerLight = Color(0xFFCCFBF1)
val OnSecondaryContainerLight = Color(0xFF134E4A)

val TertiaryLight = Color(0xFFB45309)
val OnTertiaryLight = Color(0xFFFFFFFF)
val TertiaryContainerLight = Color(0xFFFEF3C7)
val OnTertiaryContainerLight = Color(0xFF78350F)

val ErrorLight = Color(0xFFDC2626)
val OnErrorLight = Color(0xFFFFFFFF)
val ErrorContainerLight = Color(0xFFFEE2E2)
val OnErrorContainerLight = Color(0xFF7F1D1D)

val BackgroundLight = Color(0xFFF6F7FB)
val OnBackgroundLight = Color(0xFF0F172A)
val SurfaceLight = Color(0xFFFFFFFF)
val OnSurfaceLight = Color(0xFF0F172A)
val SurfaceVariantLight = Color(0xFFE8ECF4)
val OnSurfaceVariantLight = Color(0xFF475569)
val OutlineLight = Color(0xFFCBD5E1)
val OutlineVariantLight = Color(0xFFE2E8F0)

// Dark Mode — Studio Obsidian & Crisp Telemetry
val PrimaryDark = Color(0xFF60A5FA)
val OnPrimaryDark = Color(0xFF082F49)
val PrimaryContainerDark = Color(0xFF1E3A5F)
val OnPrimaryContainerDark = Color(0xFFDBEAFE)

val SecondaryDark = Color(0xFF2DD4BF)
val OnSecondaryDark = Color(0xFF042F2E)
val SecondaryContainerDark = Color(0xFF134E4A)
val OnSecondaryContainerDark = Color(0xFFCCFBF1)

val TertiaryDark = Color(0xFFFBBF24)
val OnTertiaryDark = Color(0xFF451A03)
val TertiaryContainerDark = Color(0xFF5C2D0C)
val OnTertiaryContainerDark = Color(0xFFFEF3C7)

val ErrorDark = Color(0xFFF87171)
val OnErrorDark = Color(0xFF450A0A)
val ErrorContainerDark = Color(0xFF7F1D1D)
val OnErrorContainerDark = Color(0xFFFEE2E2)

val BackgroundDark = Color(0xFF0B0F17)
val OnBackgroundDark = Color(0xFFF1F5F9)
val SurfaceDark = Color(0xFF131926)
val OnSurfaceDark = Color(0xFFF1F5F9)
val SurfaceVariantDark = Color(0xFF1E293B)
val OnSurfaceVariantDark = Color(0xFF94A3B8)
val OutlineDark = Color(0xFF334155)
val OutlineVariantDark = Color(0xFF1E293B)

// Semantic Category & Urgency Colors
object TonoSemanticColors {
  fun categoryAccent(category: MemoCategory, darkTheme: Boolean): Color = when (category) {
    MemoCategory.ACTION_ITEM -> if (darkTheme) Color(0xFF818CF8) else Color(0xFF4338CA)
    MemoCategory.REMINDER -> if (darkTheme) Color(0xFFFBBF24) else Color(0xFFB45309)
    MemoCategory.IDEA_NOTE -> if (darkTheme) Color(0xFF2DD4BF) else Color(0xFF0F766E)
    MemoCategory.ISSUE_ALERT -> if (darkTheme) Color(0xFFF87171) else Color(0xFFDC2626)
  }

  fun categoryContainer(category: MemoCategory, darkTheme: Boolean): Color = when (category) {
    MemoCategory.ACTION_ITEM -> if (darkTheme) Color(0xFF252354) else Color(0xFFE0E7FF)
    MemoCategory.REMINDER -> if (darkTheme) Color(0xFF452A08) else Color(0xFFFEF3C7)
    MemoCategory.IDEA_NOTE -> if (darkTheme) Color(0xFF0F3B38) else Color(0xFFCCFBF1)
    MemoCategory.ISSUE_ALERT -> if (darkTheme) Color(0xFF4C1618) else Color(0xFFFEE2E2)
  }

  fun urgencyColor(score: Float, darkTheme: Boolean): Color = when (UrgencyBand.fromExpectedScore(score)) {
    UrgencyBand.CALM -> if (darkTheme) Color(0xFF2DD4BF) else Color(0xFF0D9488)
    UrgencyBand.FOCUSED -> if (darkTheme) Color(0xFF60A5FA) else Color(0xFF2563EB)
    UrgencyBand.CONCERNED -> if (darkTheme) Color(0xFFFBBF24) else Color(0xFFD97706)
    UrgencyBand.URGENT -> if (darkTheme) Color(0xFFF87171) else Color(0xFFDC2626)
  }

  fun needsReviewAccent(darkTheme: Boolean): Color =
    if (darkTheme) Color(0xFFF59E0B) else Color(0xFFB45309)

  fun needsReviewContainer(darkTheme: Boolean): Color =
    if (darkTheme) Color(0xFF422006) else Color(0xFFFEF3C7)
}

package com.kosin.app.core.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// ============================================================================
// PALET WARNA RESMI KOSIN (FIGMA HIGH FIDELITY SPECIFICATION)
// Gaya: Modern, friendly, premium "soft SaaS" ungu-lavender
// ============================================================================

// Primary Purple Palette (Modern Soft Lavender, WCAG AA contrast for white text)
val KosinPrimary = Color(0xFF6C5CE7)
val KosinPrimaryVariant = Color(0xFF5D4CE0)
val KosinPrimaryGradientStart = Color(0xFF6C5CE7)
val KosinPrimaryGradientEnd = Color(0xFF8B7BFF)

// Lavender Tints & Containers
val KosinPrimaryLight = Color(0xFFEDE9FE)
val KosinPrimaryLighter = Color(0xFFF5F3FF)
val KosinPrimaryDark = Color(0xFF5646D6)

// Gradient Brush Siap Pakai untuk Header & Tombol Utama
val KosinPrimaryGradient = Brush.horizontalGradient(
    colors = listOf(KosinPrimaryGradientStart, KosinPrimaryGradientEnd)
)
val KosinHeaderGradient = Brush.verticalGradient(
    colors = listOf(KosinPrimaryGradientEnd, KosinPrimaryGradientStart)
)

// Neutral & Background (Lavender-White & Clean Card)
val KosinBackground = Color(0xFFF8F9FD)
val KosinSurface = Color(0xFFFFFFFF)
val KosinSurfaceVariant = Color(0xFFF5F3FF)
val KosinBorder = Color(0xFFE6E2FA)
val KosinDivider = Color(0xFFF0EDFC)

// Text Colors
val KosinTextPrimary = Color(0xFF1F1B3A)
val KosinTextSecondary = Color(0xFF6B6785)
val KosinTextTertiary = Color(0xFF9C97B8)
val KosinTextOnPrimary = Color(0xFFFFFFFF)

// Status Badges (Mint Green, Soft Red, Amber)
val BadgeAvailableBg = Color(0xFFD9F7E8)
val BadgeAvailableText = Color(0xFF15A06A)

val BadgeOccupiedBg = Color(0xFFFFE3E6)
val BadgeOccupiedText = Color(0xFFE5484D)

val BadgePendingBg = Color(0xFFFFF1D6)
val BadgePendingText = Color(0xFFB7791F)

// Tipe Kos Badges (Putra, Putri, Campur)
val BadgePutraBg = Color(0xFFE0F2FE)
val BadgePutraText = Color(0xFF0284C7)

val BadgePutriBg = Color(0xFFFCE7F3)
val BadgePutriText = Color(0xFFDB2777)

val BadgeCampurBg = Color(0xFFEDE9FE)
val BadgeCampurText = Color(0xFF7C3AED)

// Accent Colors
val KosinAccentAmber = Color(0xFFF59E0B)
val KosinAmberLight = Color(0xFFFEF3C7)
val KosinWhatsApp = Color(0xFF25D366)
val KosinWhatsAppDark = Color(0xFF1EBE5D)

// ============================================================================
// GRADASI WARNA TEKS BRAND KOSIN (FIGMA ONBOARDING HIGH FIDELITY)
// Tipe: Linear (Horizontal Left to Right)
// 0%: #C2A9F7 | 35%: #8156FA | 70%: #5423E6 | 100%: #4826AB
// ============================================================================
val KosinBrandGrad0 = Color(0xFFC2A9F7)
val KosinBrandGrad35 = Color(0xFF8156FA)
val KosinBrandGrad70 = Color(0xFF5423E6)
val KosinBrandGrad100 = Color(0xFF4826AB)

val KosinBrandGradient = Brush.horizontalGradient(
    0.00f to KosinBrandGrad0,
    0.35f to KosinBrandGrad35,
    0.70f to KosinBrandGrad70,
    1.00f to KosinBrandGrad100
)

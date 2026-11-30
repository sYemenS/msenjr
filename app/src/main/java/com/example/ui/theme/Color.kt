package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Clean, Minimalist, Modern App UI Palette with High-Clarity Borders & Buttons
val AppBackground = Color(0xFFF4F6FA)
val CardSurface = Color(0xFFFFFFFF)

// Crisp Card & Container Borders
val CardBorder = Color(0xFFD5D9E6)
val BrideCardBorder = Color(0xFFF3B8D8)
val GroomCardBorder = Color(0xFFC4B5FD)

// Primary Modern Purple
val ModernPurple = Color(0xFF6C2BD9)
val ModernPurpleDark = Color(0xFF4C1D95)
val ModernPurpleLight = Color(0xFFEDE9FE)

// High-Clarity Pastel & Accent Action Button Palette + Borders
val PastelPrimaryBg = Color(0xFFE9E0FF)
val PastelPrimaryText = Color(0xFF4C1D95)
val PastelPrimaryBorder = Color(0xFF8B5CF6)

val PastelEditBg = Color(0xFFFEF08A)
val PastelEditText = Color(0xFF854D0E)
val PastelEditBorder = Color(0xFFF59E0B)

val PastelVerifyBg = Color(0xFFD1FAE5)
val PastelVerifyText = Color(0xFF065F46)
val PastelVerifyBorder = Color(0xFF10B981)

val PastelDeleteBg = Color(0xFFFEE2E2)
val PastelDeleteText = Color(0xFFB91C1C)
val PastelDeleteBorder = Color(0xFFEF4444)

val PastelSecondaryBg = Color(0xFFEAF0F6)
val PastelSecondaryText = Color(0xFF1E293B)
val PastelSecondaryBorder = Color(0xFF94A3B8)

// Inputs & Typography
val InputBackground = Color(0xFFF8FAFC)
val InputBorder = Color(0xFFCBD5E1)
val TextPrimary = Color(0xFF0F172A)
val TextSecondary = Color(0xFF334155)
val TextMuted = Color(0xFF64748B)
val DividerLight = Color(0xFFD8DEE9)

// Backward-compatible aliases mapped to the Modern Purple & High-Clarity System
val EmeraldPrimary = ModernPurple
val EmeraldLight = ModernPurple
val EmeraldDark = ModernPurpleDark
val EmeraldContainer = PastelPrimaryBg
val OnEmeraldContainer = PastelPrimaryText

val GoldSecondary = ModernPurple
val GoldLight = PastelPrimaryBg
val GoldDark = ModernPurpleDark
val GoldContainer = PastelEditBg
val OnGoldContainer = PastelEditText

val AmberTertiary = PastelEditText
val AmberContainer = PastelEditBg
val OnAmberContainer = PastelEditText

val WarmBackground = AppBackground
val WarmSurface = CardSurface
val WarmSurfaceVariant = PastelSecondaryBg
val OnWarmBackground = TextPrimary
val OnWarmSurface = TextPrimary

val NeutralOutline = InputBorder
val NeutralOutlineVariant = CardBorder

// Dark Theme Colors
val DarkEmeraldPrimary = ModernPurple
val DarkEmeraldContainer = PastelPrimaryBg
val DarkGoldSecondary = ModernPurple
val DarkBackground = AppBackground
val DarkSurface = CardSurface
val DarkSurfaceVariant = PastelSecondaryBg
val DarkOnBackground = TextPrimary
val DarkOnSurface = TextPrimary

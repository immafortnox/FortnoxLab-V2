package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Restrained Graphite Pro Darkroom Palette (neutral chromatic bias for accurate photo grading)
internal val EditorField = Color(0xFF191919)
val CarbonVoid = Color(0xFF0D0F12)
val DarkroomSurface = Color(0xDC1D1D1D)
val DarkroomPanel = Color(0xD9242424)
val DarkroomElevated = Color(0xE02A2A2A)
val StudioTrough = Color(0xCF1B1B1B)

val GridHairline = Color(0xFF272B34)
val HairlineSubtle = Color(0xFF343434)
val HairlineMedium = Color(0xFF444444)
val HairlineStrong = Color(0xFF5A5A5A)
val HairlineDisabled = Color(0xFF2C2C2C)

val StudioAccent = Color(0xFFF3F4F6)
val StudioActionFill = Color(0xEBF3F4F6)
val StudioAccentBright = Color(0xFFFFFFFF)
val StudioAccentSoft = Color(0x22FFFFFF)
val StudioAccentDim = Color(0xD92B303B)

val ControlSubtle = Color(0xB92B2B2B)
val ControlIdle = Color(0xD3323232)
val ControlActive = Color(0xDA383838)
val ControlSelectedCard = Color(0xE0464646)
val ControlSelectedInk = Color(0xFF0D0F12)

// Keep the same dark backing for enabled and disabled HUD items over bright photos.
val HudScrim = Color(0xE6212121)
val HudScrimSelected = Color(0xF0393939)
val HudScrimDisabledBorder = Color(0xFF414141)
val HudScrimBorder = Color(0xFF505050)
val HudScrimSelectedBorder = Color(0xFF686868)

// Legacy compatibility aliases mapped cleanly to restrained matte graphite tones
val GlassFillTop = DarkroomPanel
val GlassFillBottom = DarkroomPanel
val GlassSelectedFillTop = DarkroomElevated
val GlassSelectedFillBottom = DarkroomElevated
val GlassOrbTop = HudScrim
val GlassOrbBottom = HudScrim
val GlassSheetTop = DarkroomPanel
val GlassSheetBottom = DarkroomPanel
val GlassCardTop = DarkroomElevated
val GlassCardBottom = DarkroomElevated
val GlassSelectedCardTop = ControlSelectedCard
val GlassSelectedCardBottom = ControlSelectedCard

val GlassChipIdle = ControlIdle
val GlassChipSubtle = ControlSubtle
val GlassChipActive = ControlActive
val GlassChipSelected = ControlSelectedCard
val GlassChipDisabled = Color(0xCD232323)
val GlassTroughBg = StudioTrough
val GlassChipBorderIdle = HairlineSubtle
val GlassChipBorderActive = HairlineMedium
val GlassChipBorderSelected = HairlineStrong

val GlassCardIdleBg = ControlSubtle
val GlassCardActiveBg = ControlIdle
val GlassCardSelectedBg = ControlSelectedCard

val GlassSegmentedPillTop = ControlSelectedCard
val GlassSegmentedPillBottom = ControlSelectedCard
val GlassSegmentedRimTop = HairlineMedium
val GlassSegmentedRimBottom = HairlineSubtle

val GlassHudPill = HudScrim
val GlassRimTop = HairlineSubtle
val GlassRimBottom = HairlineSubtle
val GlassRimSelectedBottom = HairlineStrong
val GlassRimAccent = Color(0xFFE6E8EC)
val GlassSpecularSheen = Color.Transparent
val GlassGrabberHandle = Color(0xFF5B5B5B)

val HalationRed = Color(0xFFE5534B)
val GrainSilver = Color(0xFFE4E7EE)
val StatusActiveGreen = Color(0xFF38C964)

val TextPrimary = Color(0xFFF3F4F6)
val TextSecondary = Color(0xFFC6C6C6)
val TextMuted = Color(0xFFACACAC)
val TextDisabled = Color(0xFF919191)

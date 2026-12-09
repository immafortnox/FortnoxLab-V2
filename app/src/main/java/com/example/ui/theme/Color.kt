package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Restrained Graphite Pro Darkroom Palette (neutral chromatic bias for accurate photo grading)
val CarbonVoid = Color(0xFF0D0F12)
val DarkroomSurface = Color(0xFF15181E)
val DarkroomPanel = Color(0xFF171A20)
val DarkroomElevated = Color(0xFF1F232B)
val StudioTrough = Color(0xFF101217)

val GridHairline = Color(0xFF272B34)
val HairlineSubtle = Color(0xFF2A2E38)
val HairlineMedium = Color(0xFF393F4D)
val HairlineStrong = Color(0xFF555D70)

val StudioAccent = Color(0xFFF3F4F6)
val StudioAccentBright = Color(0xFFFFFFFF)
val StudioAccentSoft = Color(0x22FFFFFF)
val StudioAccentDim = Color(0xFF2B303B)

val ControlSubtle = Color(0xFF1B1E25)
val ControlIdle = Color(0xFF22262F)
val ControlActive = Color(0xFF2B303B)
val ControlSelectedCard = Color(0xFF272C36)
val ControlSelectedInk = Color(0xFF0D0F12)

// Translucent scrim reserved strictly for floating viewport HUD over the photograph
val HudScrim = Color(0xD814171D)
val HudScrimSelected = Color(0xE8242933)
val HudScrimBorder = Color(0x2BFFFFFF)
val HudScrimSelectedBorder = Color(0x66FFFFFF)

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
val GlassChipSelected = Color(0xFF323846)
val GlassChipDisabled = Color(0xFF14161B)
val GlassTroughBg = StudioTrough
val GlassChipBorderIdle = HairlineSubtle
val GlassChipBorderActive = HairlineMedium
val GlassChipBorderSelected = Color(0xFFE6E8EC)

val GlassCardIdleBg = ControlSubtle
val GlassCardActiveBg = ControlIdle
val GlassCardSelectedBg = ControlSelectedCard

val GlassSegmentedPillTop = Color(0xFF2F3542)
val GlassSegmentedPillBottom = Color(0xFF2A2F3B)
val GlassSegmentedRimTop = HairlineMedium
val GlassSegmentedRimBottom = HairlineSubtle

val GlassHudPill = HudScrim
val GlassRimTop = HairlineSubtle
val GlassRimBottom = HairlineSubtle
val GlassRimSelectedBottom = HairlineStrong
val GlassRimAccent = Color(0xFFE6E8EC)
val GlassSpecularSheen = Color.Transparent
val GlassGrabberHandle = Color(0xFF424856)

val HalationRed = Color(0xFFE5534B)
val GrainSilver = Color(0xFFE4E7EE)
val StatusActiveGreen = Color(0xFF38C964)

val TextPrimary = Color(0xFFF3F4F6)
val TextSecondary = Color(0xFF9EA4B0)
val TextMuted = Color(0xFF6B7280)

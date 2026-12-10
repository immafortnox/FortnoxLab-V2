package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Restrained Graphite Pro Darkroom Palette (neutral chromatic bias for accurate photo grading)
internal val EditorField = Color(0xFF151515)
val CarbonVoid = Color(0xFF0D0F12)
val DarkroomSurface = Color(0xD915181E)
val DarkroomPanel = Color(0xD1171A20)
val DarkroomElevated = Color(0xD91F232B)
val StudioTrough = Color(0xD9101217)

val GridHairline = Color(0xFF272B34)
val HairlineSubtle = Color(0xFF2A2E38)
val HairlineMedium = Color(0xFF393F4D)
val HairlineStrong = Color(0xFF555D70)
val HairlineDisabled = Color(0xFF242730)

val StudioAccent = Color(0xFFF3F4F6)
val StudioActionFill = Color(0xEBF3F4F6)
val StudioAccentBright = Color(0xFFFFFFFF)
val StudioAccentSoft = Color(0x22FFFFFF)
val StudioAccentDim = Color(0xD92B303B)

val ControlSubtle = Color(0xA61B1E25)
val ControlIdle = Color(0xD122262F)
val ControlActive = Color(0xD9323844)
val ControlSelectedCard = Color(0xD93A414F)
val ControlSelectedInk = Color(0xFF0D0F12)

// Keep the same dark backing for enabled and disabled HUD items over bright photos.
val HudScrim = Color(0xD614171D)
val HudScrimSelected = Color(0xDC29313D)
val HudScrimDisabledBorder = Color(0x14FFFFFF)
val HudScrimBorder = Color(0x2EFFFFFF)
val HudScrimSelectedBorder = Color(0x59FFFFFF)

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
val GlassChipDisabled = Color(0xC914161B)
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
val GlassGrabberHandle = Color(0xFF424856)

val HalationRed = Color(0xFFE5534B)
val GrainSilver = Color(0xFFE4E7EE)
val StatusActiveGreen = Color(0xFF38C964)

val TextPrimary = Color(0xFFF3F4F6)
val TextSecondary = Color(0xFFB7BDC8)
val TextMuted = Color(0xFFA4ACBA)
val TextDisabled = Color(0xFF949BA8)

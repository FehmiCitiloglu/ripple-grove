package com.ripplegrove.presentation

import com.badlogic.gdx.graphics.Color
import com.ripplegrove.core.BiomeRegion

/**
 * Centralized Design Token System for Ripple Grove 2.0.
 * Art Direction: Stylized Cozy Nature + Miniature Diorama + Premium Casual Game UI.
 */
object DesignTokens {
    // Core Palette Tokens
    val deepForest = Color(0x10 / 255f, 0x2F / 255f, 0x28 / 255f, 1f)       // #102F28
    val forestSurface = Color(0x20 / 255f, 0x4D / 255f, 0x40 / 255f, 1f)    // #204D40
    val forestCard = Color(0x1A / 255f, 0x42 / 255f, 0x37 / 255f, 0.96f)    // #1A4237
    val forestElevated = Color(0x28 / 255f, 0x5E / 255f, 0x4E / 255f, 1f)   // #285E4E
    val freshGrass = Color(0x56 / 255f, 0xBE / 255f, 0x86 / 255f, 1f)       // #56BE86
    val lushMoss = Color(0x3B / 255f, 0x9B / 255f, 0x6B / 255f, 1f)         // #3B9B6B
    val waterTurquoise = Color(0x43 / 255f, 0xCD / 255f, 0xD1 / 255f, 1f)   // #43CDD1
    val waterDeep = Color(0x1D / 255f, 0x7A / 255f, 0x85 / 255f, 1f)        // #1D7A85
    val waterFoam = Color(0xC8 / 255f, 0xFA / 255f, 0xFC / 255f, 1f)        // #C8FAFC
    val warmSand = Color(0xDD / 255f, 0xC5 / 255f, 0x9C / 255f, 1f)         // #DDC59C
    val dryEarth = Color(0x78 / 255f, 0x65 / 255f, 0x4E / 255f, 1f)         // #78654E
    val creamText = Color(0xFF / 255f, 0xF5 / 255f, 0xDC / 255f, 1f)        // #FFF5DC
    val creamSubtle = Color(0xD8 / 255f, 0xEC / 255f, 0xE2 / 255f, 0.92f)   // #D8ECE2
    val goldAccent = Color(0xFF / 255f, 0xD8 / 255f, 0x77 / 255f, 1f)       // #FFD877
    val softLavender = Color(0xAA / 255f, 0x96 / 255f, 0xDF / 255f, 1f)     // #AA96DF
    val shadowDark = Color(0x06 / 255f, 0x18 / 255f, 0x14 / 255f, 0.65f)    // #061814

    // Layout & Safe-Area Tokens (Virtual 720x1280+ coordinates)
    const val SAFE_TOP_DEFAULT = 44f
    const val SAFE_BOTTOM_DEFAULT = 32f
    const val SCREEN_PAD_X = 32f
    const val MIN_TOUCH_TARGET = 58f
}

data class BiomeVisualPalette(
    val skyTop: Color,
    val skyBottom: Color,
    val waterSurround: Color,
    val drySoil: Color,
    val fertileGrass: Color,
    val ringBase: Color,
    val ringHighlight: Color,
    val dryChannelTrough: Color,
    val waterPrimary: Color,
    val waterFoam: Color,
    val particleTint: Color,
    val cardAccent: Color,
    val iconSprite: String
)

object BiomeThemes {

    private val palettes = mapOf(
        BiomeRegion.FIRST_SPRING to BiomeVisualPalette(
            skyTop = Color(0.06f, 0.18f, 0.16f, 1f),
            skyBottom = Color(0.13f, 0.32f, 0.27f, 1f),
            waterSurround = Color(0.09f, 0.26f, 0.25f, 1f),
            drySoil = Color(0.56f, 0.48f, 0.37f, 1f),
            fertileGrass = Color(0.34f, 0.75f, 0.53f, 1f),
            ringBase = Color(0.66f, 0.59f, 0.48f, 1f),
            ringHighlight = Color(0.87f, 0.77f, 0.61f, 1f),
            dryChannelTrough = Color(0.28f, 0.24f, 0.19f, 1f),
            waterPrimary = Color(0.26f, 0.80f, 0.82f, 1f),
            waterFoam = Color(0.78f, 0.98f, 0.99f, 1f),
            particleTint = Color(1.00f, 0.85f, 0.47f, 0.90f),
            cardAccent = Color(0.34f, 0.75f, 0.53f, 1f),
            iconSprite = "sprites/tree_pine_bloom.png"
        ),
        BiomeRegion.MOSS_GARDENS to BiomeVisualPalette(
            skyTop = Color(0.05f, 0.17f, 0.13f, 1f),
            skyBottom = Color(0.11f, 0.29f, 0.21f, 1f),
            waterSurround = Color(0.07f, 0.23f, 0.18f, 1f),
            drySoil = Color(0.46f, 0.44f, 0.34f, 1f),
            fertileGrass = Color(0.26f, 0.70f, 0.45f, 1f),
            ringBase = Color(0.48f, 0.58f, 0.46f, 1f),
            ringHighlight = Color(0.68f, 0.80f, 0.64f, 1f),
            dryChannelTrough = Color(0.22f, 0.27f, 0.21f, 1f),
            waterPrimary = Color(0.22f, 0.84f, 0.76f, 1f),
            waterFoam = Color(0.72f, 0.98f, 0.90f, 1f),
            particleTint = Color(0.58f, 0.98f, 0.74f, 0.90f),
            cardAccent = Color(0.30f, 0.78f, 0.58f, 1f),
            iconSprite = "sprites/mushroom_cluster_bloom.png"
        ),
        BiomeRegion.CRYSTAL_STREAMS to BiomeVisualPalette(
            skyTop = Color(0.09f, 0.12f, 0.24f, 1f),
            skyBottom = Color(0.16f, 0.21f, 0.38f, 1f),
            waterSurround = Color(0.12f, 0.16f, 0.30f, 1f),
            drySoil = Color(0.44f, 0.42f, 0.54f, 1f),
            fertileGrass = Color(0.32f, 0.68f, 0.72f, 1f),
            ringBase = Color(0.52f, 0.54f, 0.68f, 1f),
            ringHighlight = Color(0.72f, 0.76f, 0.92f, 1f),
            dryChannelTrough = Color(0.23f, 0.24f, 0.35f, 1f),
            waterPrimary = Color(0.38f, 0.80f, 0.98f, 1f),
            waterFoam = Color(0.84f, 0.94f, 1.00f, 1f),
            particleTint = Color(0.76f, 0.66f, 0.98f, 0.90f),
            cardAccent = Color(0.67f, 0.59f, 0.87f, 1f),
            iconSprite = "sprites/crystal_spire_bloom.png"
        ),
        BiomeRegion.WIND_MEADOWS to BiomeVisualPalette(
            skyTop = Color(0.10f, 0.21f, 0.23f, 1f),
            skyBottom = Color(0.18f, 0.35f, 0.31f, 1f),
            waterSurround = Color(0.13f, 0.28f, 0.29f, 1f),
            drySoil = Color(0.58f, 0.50f, 0.38f, 1f),
            fertileGrass = Color(0.42f, 0.78f, 0.52f, 1f),
            ringBase = Color(0.68f, 0.60f, 0.48f, 1f),
            ringHighlight = Color(0.88f, 0.80f, 0.68f, 1f),
            dryChannelTrough = Color(0.31f, 0.27f, 0.21f, 1f),
            waterPrimary = Color(0.28f, 0.82f, 0.92f, 1f),
            waterFoam = Color(0.82f, 0.97f, 1.00f, 1f),
            particleTint = Color(1.00f, 0.76f, 0.86f, 0.90f),
            cardAccent = Color(0.96f, 0.68f, 0.78f, 1f),
            iconSprite = "sprites/tree_sakura_bloom.png"
        ),
        BiomeRegion.MOONLIT_FOREST to BiomeVisualPalette(
            skyTop = Color(0.04f, 0.09f, 0.17f, 1f),
            skyBottom = Color(0.09f, 0.17f, 0.28f, 1f),
            waterSurround = Color(0.06f, 0.13f, 0.22f, 1f),
            drySoil = Color(0.34f, 0.37f, 0.46f, 1f),
            fertileGrass = Color(0.22f, 0.58f, 0.60f, 1f),
            ringBase = Color(0.40f, 0.46f, 0.58f, 1f),
            ringHighlight = Color(0.60f, 0.68f, 0.84f, 1f),
            dryChannelTrough = Color(0.18f, 0.21f, 0.29f, 1f),
            waterPrimary = Color(0.26f, 0.92f, 0.92f, 1f),
            waterFoam = Color(0.78f, 1.00f, 0.98f, 1f),
            particleTint = Color(0.50f, 0.98f, 0.95f, 0.92f),
            cardAccent = Color(0.35f, 0.85f, 0.88f, 1f),
            iconSprite = "sprites/flower_lotus_bloom.png"
        ),
        BiomeRegion.LIVING_SANCTUARY to BiomeVisualPalette(
            skyTop = Color(0.08f, 0.20f, 0.17f, 1f),
            skyBottom = Color(0.16f, 0.36f, 0.29f, 1f),
            waterSurround = Color(0.11f, 0.27f, 0.25f, 1f),
            drySoil = Color(0.54f, 0.47f, 0.38f, 1f),
            fertileGrass = Color(0.34f, 0.78f, 0.56f, 1f),
            ringBase = Color(0.66f, 0.60f, 0.50f, 1f),
            ringHighlight = Color(0.90f, 0.82f, 0.68f, 1f),
            dryChannelTrough = Color(0.29f, 0.26f, 0.22f, 1f),
            waterPrimary = Color(0.26f, 0.86f, 0.94f, 1f),
            waterFoam = Color(0.85f, 0.98f, 1.00f, 1f),
            particleTint = Color(1.00f, 0.86f, 0.48f, 0.92f),
            cardAccent = Color(1.00f, 0.85f, 0.47f, 1f),
            iconSprite = "sprites/spring_fountain.png"
        )
    )

    fun forRegion(region: BiomeRegion): BiomeVisualPalette =
        palettes[region] ?: palettes.getValue(BiomeRegion.FIRST_SPRING)
}

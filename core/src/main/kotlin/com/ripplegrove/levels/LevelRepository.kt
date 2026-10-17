package com.ripplegrove.levels

import com.ripplegrove.core.*

/**
 * Central repository of the 60 campaign levels across 6 biomes, plus the Daily Challenge
 * and Endless Procedural Grove generators.
 */
object LevelRepository {

    const val TOTAL_CAMPAIGN_LEVELS = 60
    const val LEVELS_PER_REGION = 10

    private val campaignCache: List<LevelDefinition> by lazy {
        buildCampaignLevels()
    }

    fun getAllCampaignLevels(): List<LevelDefinition> = campaignCache

    fun getCampaignLevel(id: Int): LevelDefinition {
        val clamped = id.coerceIn(1, TOTAL_CAMPAIGN_LEVELS)
        return campaignCache[clamped - 1]
    }

    fun getLevelsForRegion(region: BiomeRegion): List<LevelDefinition> {
        return campaignCache.filter { it.region == region }
    }

    /**
     * Generates a deterministic offline Daily Challenge puzzle for [epochDay].
     */
    fun getDailyChallenge(epochDay: Long): LevelDefinition {
        val regionIdx = ((epochDay % BiomeRegion.entries.size).toInt() + BiomeRegion.entries.size) % BiomeRegion.entries.size
        val region = BiomeRegion.fromIndex(regionIdx)
        val seed = epochDay * 1_000_003L + 20261017L
        return ProceduralLevelGenerator.generateVerifiedLevel(
            id = 9000 + (epochDay % 1000).toInt(),
            region = region,
            levelInRegion = 1,
            baseSeed = seed,
            ringCount = 3 + ((epochDay % 2).toInt().coerceAtLeast(0)),
            plantCount = 3,
            minStepClicksRange = 3..8,
            isProcedural = true,
            isDailyChallenge = true
        )
    }

    /**
     * Generates a deterministic procedural puzzle from the Endless Grove pool.
     */
    fun getProceduralPoolLevel(poolIndex: Int, region: BiomeRegion): LevelDefinition {
        val seed = 777_000L + poolIndex * 31_337L + region.index * 997L
        return ProceduralLevelGenerator.generateVerifiedLevel(
            id = 1000 + poolIndex,
            region = region,
            levelInRegion = poolIndex,
            baseSeed = seed,
            ringCount = (3 + (poolIndex % 2)).coerceIn(3, 5),
            plantCount = (3 + (poolIndex % 2)).coerceIn(3, 4),
            minStepClicksRange = 3..10,
            isProcedural = true,
            isDailyChallenge = false
        )
    }

    private fun buildCampaignLevels(): List<LevelDefinition> {
        val list = ArrayList<LevelDefinition>(TOTAL_CAMPAIGN_LEVELS)

        // Handcrafted Onboarding Vertical Slice (Levels 1..5 in Region 1 — First Spring)
        list.add(createHandcraftedLevel1())
        list.add(createHandcraftedLevel2())
        list.add(createHandcraftedLevel3())
        list.add(createHandcraftedLevel4())
        list.add(createHandcraftedLevel5())

        // Remaining Campaign Levels 6..60 across all 6 Regions using deterministic curated seeds
        for (levelId in 6..TOTAL_CAMPAIGN_LEVELS) {
            val regionIndex = (levelId - 1) / LEVELS_PER_REGION
            val levelInRegion = ((levelId - 1) % LEVELS_PER_REGION) + 1
            val region = BiomeRegion.fromIndex(regionIndex)
            val tutorialKey = when (levelId) {
                11 -> "tutorial_region_2"
                21 -> "tutorial_region_3"
                31 -> "tutorial_region_4"
                41 -> "tutorial_region_5"
                51 -> "tutorial_region_6"
                else -> null
            }
            val curatedSeed = 100_000L + levelId * 12_347L + regionIndex * 5_003L
            val generated = ProceduralLevelGenerator.generateVerifiedLevel(
                id = levelId,
                region = region,
                levelInRegion = levelInRegion,
                baseSeed = curatedSeed,
                ringCount = ProceduralLevelGenerator.defaultRingCountForRegion(region, levelInRegion),
                plantCount = ProceduralLevelGenerator.defaultPlantCountForRegion(region, levelInRegion),
                minStepClicksRange = ProceduralLevelGenerator.defaultStepRangeForRegion(region, levelInRegion),
                isProcedural = false,
                isDailyChallenge = false
            ).copy(tutorialKey = tutorialKey)
            list.add(generated)
        }

        return list
    }

    private fun emptyRingSegments(sectorCount: Int = 8): MutableList<ChannelSegment> =
        MutableList(sectorCount) { ChannelSegment() }

    /**
     * Level 1: "Awakening the Spring"
     * 2 rings, 2 Emerald Pines at North (0) and South (4).
     * Ring 0 is already aligned; Ring 1 is rotated 1 step off. Solvable in 1 effortless drag/tap!
     */
    private fun createHandcraftedLevel1(): LevelDefinition {
        val r0 = emptyRingSegments()
        r0[0] = ChannelSegment(hasInnerPort = true, hasOuterPort = true)
        r0[4] = ChannelSegment(hasInnerPort = true, hasOuterPort = true)

        val r1 = emptyRingSegments()
        r1[0] = ChannelSegment(hasInnerPort = true, hasOuterPort = true)
        r1[4] = ChannelSegment(hasInnerPort = true, hasOuterPort = true)

        return LevelDefinition(
            id = 1,
            region = BiomeRegion.FIRST_SPRING,
            levelInRegion = 1,
            springOutputSectors = setOf(0, 4),
            rings = listOf(
                RingDefinition(0, 8, r0, initialRotation = 0),
                RingDefinition(1, 8, r1, initialRotation = 7) // 1 clockwise step to align to 0
            ),
            plants = listOf(
                PlantTarget("p1_0", 1, 0, PlantSpecies.EMERALD_PINE),
                PlantTarget("p1_1", 1, 4, PlantSpecies.EMERALD_PINE)
            ),
            parMoves = 1,
            seed = 1L,
            isProcedural = false,
            tutorialKey = "tutorial_1"
        )
    }

    /**
     * Level 2: "Twin Ripples"
     * 2 rings, 2 plants at East (2) and West (6). Both rings rotated out of alignment.
     */
    private fun createHandcraftedLevel2(): LevelDefinition {
        val r0 = emptyRingSegments()
        r0[2] = ChannelSegment(hasInnerPort = true, hasOuterPort = true)
        r0[6] = ChannelSegment(hasInnerPort = true, hasOuterPort = true)

        val r1 = emptyRingSegments()
        r1[2] = ChannelSegment(hasInnerPort = true, hasOuterPort = true)
        r1[6] = ChannelSegment(hasInnerPort = true, hasOuterPort = true)

        return LevelDefinition(
            id = 2,
            region = BiomeRegion.FIRST_SPRING,
            levelInRegion = 2,
            springOutputSectors = setOf(2, 6),
            rings = listOf(
                RingDefinition(0, 8, r0, initialRotation = 1),
                RingDefinition(1, 8, r1, initialRotation = 6)
            ),
            plants = listOf(
                PlantTarget("p2_0", 1, 2, PlantSpecies.EMERALD_PINE),
                PlantTarget("p2_1", 1, 6, PlantSpecies.WATER_LOTUS)
            ),
            parMoves = 2,
            seed = 2L,
            isProcedural = false,
            tutorialKey = "tutorial_2"
        )
    }

    /**
     * Level 3: "The Curved Brook"
     * Introduces lateral ring channels! Spring outputs at North (0) and South (4),
     * while Water Lotuses sit at NE (1) and SW (5).
     */
    private fun createHandcraftedLevel3(): LevelDefinition {
        val r0 = emptyRingSegments()
        r0[0] = ChannelSegment(hasInnerPort = true, connectsCw = true)
        r0[1] = ChannelSegment(connectsCcw = true, hasOuterPort = true)
        r0[4] = ChannelSegment(hasInnerPort = true, connectsCw = true)
        r0[5] = ChannelSegment(connectsCcw = true, hasOuterPort = true)

        val r1 = emptyRingSegments()
        r1[1] = ChannelSegment(hasInnerPort = true, hasOuterPort = true)
        r1[5] = ChannelSegment(hasInnerPort = true, hasOuterPort = true)

        return LevelDefinition(
            id = 3,
            region = BiomeRegion.FIRST_SPRING,
            levelInRegion = 3,
            springOutputSectors = setOf(0, 4),
            rings = listOf(
                RingDefinition(0, 8, r0, initialRotation = 6),
                RingDefinition(1, 8, r1, initialRotation = 2)
            ),
            plants = listOf(
                PlantTarget("p3_0", 1, 1, PlantSpecies.WATER_LOTUS),
                PlantTarget("p3_1", 1, 5, PlantSpecies.WATER_LOTUS)
            ),
            parMoves = 2,
            seed = 3L,
            isProcedural = false,
            tutorialKey = "tutorial_3"
        )
    }

    /**
     * Level 4: "Branching Delta"
     * Single spring source at North (0) splits laterally in Ring 0 to feed three plants (7, 0, 1).
     */
    private fun createHandcraftedLevel4(): LevelDefinition {
        val r0 = emptyRingSegments()
        r0[7] = ChannelSegment(connectsCw = true, hasOuterPort = true)
        r0[0] = ChannelSegment(hasInnerPort = true, hasOuterPort = true, connectsCw = true, connectsCcw = true)
        r0[1] = ChannelSegment(connectsCcw = true, hasOuterPort = true)

        val r1 = emptyRingSegments()
        r1[7] = ChannelSegment(hasInnerPort = true, hasOuterPort = true)
        r1[0] = ChannelSegment(hasInnerPort = true, hasOuterPort = true)
        r1[1] = ChannelSegment(hasInnerPort = true, hasOuterPort = true)

        return LevelDefinition(
            id = 4,
            region = BiomeRegion.FIRST_SPRING,
            levelInRegion = 4,
            springOutputSectors = setOf(0),
            rings = listOf(
                RingDefinition(0, 8, r0, initialRotation = 3),
                RingDefinition(1, 8, r1, initialRotation = 5)
            ),
            plants = listOf(
                PlantTarget("p4_0", 1, 7, PlantSpecies.EMERALD_PINE),
                PlantTarget("p4_1", 1, 0, PlantSpecies.WATER_LOTUS),
                PlantTarget("p4_2", 1, 1, PlantSpecies.EMERALD_PINE)
            ),
            parMoves = 2,
            seed = 4L,
            isProcedural = false,
            tutorialKey = "tutorial_4"
        )
    }

    /**
     * Level 5: "Three Living Rings"
     * Introduces 3 concentric rings with 3 plants around the island.
     */
    private fun createHandcraftedLevel5(): LevelDefinition {
        val r0 = emptyRingSegments()
        r0[0] = ChannelSegment(hasInnerPort = true, hasOuterPort = true)
        r0[4] = ChannelSegment(hasInnerPort = true, hasOuterPort = true, connectsCw = true)
        r0[5] = ChannelSegment(connectsCcw = true, hasOuterPort = true)

        val r1 = emptyRingSegments()
        r1[0] = ChannelSegment(hasInnerPort = true, hasOuterPort = true)
        r1[4] = ChannelSegment(hasInnerPort = true, hasOuterPort = true)
        r1[5] = ChannelSegment(hasInnerPort = true, hasOuterPort = true)

        val r2 = emptyRingSegments()
        r2[0] = ChannelSegment(hasInnerPort = true, hasOuterPort = true)
        r2[4] = ChannelSegment(hasInnerPort = true, hasOuterPort = true)
        r2[5] = ChannelSegment(hasInnerPort = true, hasOuterPort = true)

        return LevelDefinition(
            id = 5,
            region = BiomeRegion.FIRST_SPRING,
            levelInRegion = 5,
            springOutputSectors = setOf(0, 4),
            rings = listOf(
                RingDefinition(0, 8, r0, initialRotation = 2),
                RingDefinition(1, 8, r1, initialRotation = 6),
                RingDefinition(2, 8, r2, initialRotation = 1)
            ),
            plants = listOf(
                PlantTarget("p5_0", 2, 0, PlantSpecies.EMERALD_PINE),
                PlantTarget("p5_1", 2, 4, PlantSpecies.WATER_LOTUS),
                PlantTarget("p5_2", 2, 5, PlantSpecies.EMERALD_PINE)
            ),
            parMoves = 3,
            seed = 5L,
            isProcedural = false,
            tutorialKey = "tutorial_5"
        )
    }
}

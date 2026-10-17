package com.ripplegrove.core

import kotlinx.serialization.Serializable

/**
 * The six visually and mechanically distinct regions of Ripple Grove.
 */
@Serializable
enum class BiomeRegion(
    val index: Int,
    val id: String,
    val titleKey: String,
    val subtitleKey: String,
    val requiredCompletedLevels: Int
) {
    FIRST_SPRING(0, "first_spring", "region_1_title", "region_1_sub", 0),
    MOSS_GARDENS(1, "moss_gardens", "region_2_title", "region_2_sub", 8),
    CRYSTAL_STREAMS(2, "crystal_streams", "region_3_title", "region_3_sub", 18),
    WIND_MEADOWS(3, "wind_meadows", "region_4_title", "region_4_sub", 28),
    MOONLIT_FOREST(4, "moonlit_forest", "region_5_title", "region_5_sub", 38),
    LIVING_SANCTUARY(5, "living_sanctuary", "region_6_title", "region_6_sub", 48);

    companion object {
        fun fromIndex(index: Int): BiomeRegion = entries.getOrElse(index.coerceIn(0, entries.lastIndex)) { FIRST_SPRING }
    }
}

@Serializable
enum class PlantSpecies(
    val id: String,
    val nameKey: String,
    val descKey: String,
    val dormantSprite: String,
    val bloomSprite: String,
    val unlockLevel: Int
) {
    EMERALD_PINE(
        "emerald_pine",
        "flora_pine_name",
        "flora_pine_desc",
        "sprites/tree_pine_dormant.png",
        "sprites/tree_pine_bloom.png",
        1
    ),
    WATER_LOTUS(
        "water_lotus",
        "flora_lotus_name",
        "flora_lotus_desc",
        "sprites/flower_lotus_dormant.png",
        "sprites/flower_lotus_bloom.png",
        3
    ),
    SAKURA_BLOSSOM(
        "sakura_blossom",
        "flora_sakura_name",
        "flora_sakura_desc",
        "sprites/tree_sakura_dormant.png",
        "sprites/tree_sakura_bloom.png",
        11
    ),
    LUMINOUS_MUSHROOM(
        "luminous_mushroom",
        "flora_mushroom_name",
        "flora_mushroom_desc",
        "sprites/mushroom_cluster_dormant.png",
        "sprites/mushroom_cluster_bloom.png",
        21
    ),
    CRYSTAL_SPIRE_FLORA(
        "crystal_spire_flora",
        "flora_crystal_name",
        "flora_crystal_desc",
        "sprites/crystal_spire_dormant.png",
        "sprites/crystal_spire_bloom.png",
        31
    ),
    SANCTUARY_ANCIENT_TREE(
        "sanctuary_tree",
        "flora_sanctuary_name",
        "flora_sanctuary_desc",
        "sprites/tree_sakura_dormant.png",
        "sprites/tree_sakura_bloom.png",
        45
    )
}

@Serializable
enum class CreatureSpecies(
    val id: String,
    val nameKey: String,
    val descKey: String,
    val sprite: String,
    val unlockLevel: Int
) {
    GOLDEN_BUTTERFLY("golden_butterfly", "fauna_butterfly_name", "fauna_butterfly_desc", "sprites/creature_butterfly.png", 2),
    AZURE_DARTER("azure_darter", "fauna_darter_name", "fauna_darter_desc", "sprites/creature_butterfly.png", 12),
    CRYSTAL_DRAGONFLY("crystal_dragonfly", "fauna_dragonfly_name", "fauna_dragonfly_desc", "sprites/creature_butterfly.png", 24),
    MEADOW_SWALLOWTAIL("meadow_swallowtail", "fauna_swallowtail_name", "fauna_swallowtail_desc", "sprites/creature_butterfly.png", 35),
    LUNAR_MOTH("lunar_moth", "fauna_moth_name", "fauna_moth_desc", "sprites/creature_butterfly.png", 44),
    SANCTUARY_SPIRIT("sanctuary_spirit", "fauna_spirit_name", "fauna_spirit_desc", "sprites/creature_butterfly.png", 55)
}

/**
 * Defines a single sector slot on a concentric ring in the ring's local unrotated coordinates.
 *
 * @param hasInnerPort Connects radially inward to ring r-1 (or the central spring if r == 0).
 * @param hasOuterPort Connects radially outward to ring r+1 (or a shoreline/socket plant).
 * @param connectsCw Connects clockwise along the same ring r to local sector (s + 1) % sectorCount.
 * @param connectsCcw Connects counter-clockwise along the same ring r to local sector (s - 1 + sectorCount) % sectorCount.
 * @param isCrystalResonator Region 3+ mechanic: powers conditional crystal gates when watered.
 * @param isConditionalGate Region 3+ mechanic: only allows water flow if at least one Crystal Resonator is watered.
 * @param hasWindPollination Region 4+ mechanic: grants wind-assisted bonus pollination when watered.
 * @param isLunarChannel Region 5+ mechanic: bioluminescent night conduit.
 */
@Serializable
data class ChannelSegment(
    val hasInnerPort: Boolean = false,
    val hasOuterPort: Boolean = false,
    val connectsCw: Boolean = false,
    val connectsCcw: Boolean = false,
    val isCrystalResonator: Boolean = false,
    val isConditionalGate: Boolean = false,
    val hasWindPollination: Boolean = false,
    val isLunarChannel: Boolean = false
) {
    val isEmpty: Boolean
        get() = !hasInnerPort && !hasOuterPort && !connectsCw && !connectsCcw
}

/**
 * Represents one concentric rotatable ring on the island.
 */
@Serializable
data class RingDefinition(
    val ringIndex: Int,
    val sectorCount: Int = 8,
    val segments: List<ChannelSegment>,
    val initialRotation: Int = 0,
    val stepIncrement: Int = 1,
    val isLocked: Boolean = false
) {
    init {
        require(segments.size == sectorCount) {
            "Ring $ringIndex must have exactly $sectorCount segments, found ${segments.size}"
        }
    }

    /**
     * Returns the ChannelSegment currently positioned at [worldSector] when this ring is rotated
     * clockwise by [rotationSteps] sectors.
     */
    fun segmentAtWorldSector(worldSector: Int, rotationSteps: Int): ChannelSegment {
        val normalizedRot = ((rotationSteps % sectorCount) + sectorCount) % sectorCount
        val localSector = ((worldSector - normalizedRot) % sectorCount + sectorCount) % sectorCount
        return segments[localSector]
    }
}

/**
 * Represents a plant or habitat requiring irrigation to bloom.
 */
@Serializable
data class PlantTarget(
    val id: String,
    val ringIndex: Int,
    val worldSector: Int,
    val species: PlantSpecies = PlantSpecies.EMERALD_PINE,
    val isOptionalBonus: Boolean = false
)

/**
 * Complete immutable definition of a puzzle level.
 */
@Serializable
data class LevelDefinition(
    val id: Int,
    val region: BiomeRegion,
    val levelInRegion: Int,
    val sectorCount: Int = 8,
    val springOutputSectors: Set<Int>,
    val rings: List<RingDefinition>,
    val plants: List<PlantTarget>,
    val parMoves: Int,
    val seed: Long = 0L,
    val isProcedural: Boolean = false,
    val isDailyChallenge: Boolean = false,
    val tutorialKey: String? = null,
    val windDirectionSector: Int? = null
) {
    val ringCount: Int get() = rings.size
    val requiredPlants: List<PlantTarget> get() = plants.filter { !it.isOptionalBonus }
}

/**
 * Coordinates of a sector node in world space.
 */
@Serializable
data class NodeCoord(
    val ringIndex: Int,
    val worldSector: Int
)

/**
 * Directed or undirected water flow connection between two nodes (or from the center spring).
 */
@Serializable
data class FlowEdge(
    val fromRing: Int, // -1 indicates Center Spring
    val fromSector: Int,
    val toRing: Int,
    val toSector: Int
)

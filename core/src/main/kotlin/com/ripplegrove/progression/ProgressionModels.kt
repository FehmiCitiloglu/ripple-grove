package com.ripplegrove.progression

import kotlinx.serialization.Serializable

@Serializable
enum class GraphicsQuality {
    AUTO,
    LOW,
    MEDIUM,
    HIGH
}

@Serializable
data class LevelCompletionRecord(
    val levelId: Int,
    val bestMoves: Int,
    val starsEarned: Int,
    val completionsCount: Int = 1,
    val solvedWithoutHints: Boolean = true
)

@Serializable
data class UserSettings(
    val soundEnabled: Boolean = true,
    val musicEnabled: Boolean = true,
    val soundVolume: Float = 0.85f,
    val musicVolume: Float = 0.65f,
    val hapticsEnabled: Boolean = true,
    val reducedMotion: Boolean = false,
    val highContrastMode: Boolean = false,
    val graphicsQuality: GraphicsQuality = GraphicsQuality.AUTO,
    val tapToRotateMode: Boolean = false,
    val tutorialCompleted: Boolean = false,
    val languageCode: String = "en",
    val analyticsOptIn: Boolean = false
)

@Serializable
enum class CosmeticItem(
    val id: String,
    val category: CosmeticCategory,
    val titleKey: String,
    val petalCost: Int,
    val primaryColorHex: Int,
    val accentColorHex: Int
) {
    ANCIENT_STONE("ancient_stone", CosmeticCategory.RING_MATERIAL, "cosmetic_stone", 0, 0x766854, 0xDDC59C),
    MOSSY_JADE("mossy_jade", CosmeticCategory.RING_MATERIAL, "cosmetic_jade", 40, 0x3A6B54, 0x56BE86),
    CRYSTAL_QUARTZ("crystal_quartz", CosmeticCategory.RING_MATERIAL, "cosmetic_quartz", 75, 0x4E5D8C, 0xAA96DF),
    GOLDEN_AMBER("golden_amber", CosmeticCategory.RING_MATERIAL, "cosmetic_amber", 110, 0x7A5C38, 0xFFD877),
    LUNAR_SILVER("lunar_silver", CosmeticCategory.RING_MATERIAL, "cosmetic_silver", 150, 0x46526E, 0xB8C9F5),

    PURE_SPRING("pure_spring", CosmeticCategory.WATER_SHIMMER, "cosmetic_water_pure", 0, 0x43CDD1, 0xB8F8FA),
    EMERALD_DEW("emerald_dew", CosmeticCategory.WATER_SHIMMER, "cosmetic_water_emerald", 50, 0x36D69E, 0xA8FCE2),
    SAKURA_STREAM("sakura_stream", CosmeticCategory.WATER_SHIMMER, "cosmetic_water_sakura", 90, 0xF078B8, 0xFFC2E2),
    STARLIGHT_RIPPLE("starlight_ripple", CosmeticCategory.WATER_SHIMMER, "cosmetic_water_star", 130, 0x7A88FF, 0xD2D8FF)
}

@Serializable
enum class CosmeticCategory {
    RING_MATERIAL,
    WATER_SHIMMER
}

@Serializable
enum class SanctuaryElement(
    val id: String,
    val titleKey: String,
    val requiredCompletedLevels: Int,
    val optionalPetalUnlockCost: Int,
    val spritePath: String
) {
    SPRING_HEART("spring_heart", "sanc_spring", 0, 0, "sprites/spring_fountain.png"),
    MOSS_BOULDERS("moss_boulders", "sanc_boulders", 1, 15, "sprites/decorative_rock.png"),
    EMERALD_PINES("emerald_pines", "sanc_pines", 2, 25, "sprites/tree_pine_bloom.png"),
    LOTUS_LAGOON("lotus_lagoon", "sanc_lotus", 4, 35, "sprites/flower_lotus_bloom.png"),
    GOLDEN_BUTTERFLIES("golden_butterflies", "sanc_butterflies", 6, 45, "sprites/creature_butterfly.png"),
    SAKURA_PAVILION("sakura_pavilion", "sanc_sakura", 10, 60, "sprites/tree_sakura_bloom.png"),
    LUMINOUS_MUSHROOMS("luminous_mushrooms", "sanc_mushrooms", 18, 80, "sprites/mushroom_cluster_bloom.png"),
    CRYSTAL_OBELISKS("crystal_obelisks", "sanc_crystals", 26, 100, "sprites/crystal_spire_bloom.png"),
    ANCIENT_WORLD_TREE("ancient_world_tree", "sanc_world_tree", 40, 140, "sprites/tree_sakura_bloom.png")
}

@Serializable
enum class AchievementDef(
    val id: String,
    val titleKey: String,
    val descKey: String,
    val petalReward: Int
) {
    FIRST_AWAKENING("first_awakening", "ach_first_title", "ach_first_desc", 15),
    TEN_PUZZLES("ten_puzzles", "ach_ten_title", "ach_ten_desc", 30),
    PURE_MIND_NO_HINTS("pure_mind", "ach_pure_title", "ach_pure_desc", 25),
    BIOME_RESTORER("biome_restorer", "ach_biome_title", "ach_biome_desc", 50),
    BOTANICAL_SCHOLAR("botanical_scholar", "ach_scholar_title", "ach_scholar_desc", 40),
    DAILY_CARETAKER("daily_caretaker", "ach_daily_title", "ach_daily_desc", 30),
    SANCTUARY_GUARDIAN("sanctuary_guardian", "ach_sanctuary_title", "ach_sanctuary_desc", 60)
}

@Serializable
data class SaveData(
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val completedLevels: Map<Int, LevelCompletionRecord> = emptyMap(),
    val highestUnlockedLevel: Int = 1,
    val flowerPetals: Int = 20,
    val hintTokens: Int = 3,
    val unlockedCosmetics: Set<String> = setOf(CosmeticItem.ANCIENT_STONE.id, CosmeticItem.PURE_SPRING.id),
    val selectedRingCosmetic: String = CosmeticItem.ANCIENT_STONE.id,
    val selectedWaterCosmetic: String = CosmeticItem.PURE_SPRING.id,
    val unlockedSanctuaryElements: Set<String> = setOf(SanctuaryElement.SPRING_HEART.id),
    val sanctuaryLayoutVariant: Int = 0,
    val discoveredSpeciesIds: Set<String> = setOf("emerald_pine"),
    val unlockedAchievements: Set<String> = emptySet(),
    val completedDailyEpochDays: Set<Long> = emptySet(),
    val processedRewardRequestIds: Set<String> = emptySet(),
    val settings: UserSettings = UserSettings()
) {
    val totalStarsEarned: Int
        get() = completedLevels.values.sumOf { it.starsEarned }

    companion object {
        const val CURRENT_SCHEMA_VERSION = 3
    }
}

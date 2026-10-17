package com.ripplegrove.testing

import com.ripplegrove.core.BiomeRegion
import com.ripplegrove.levels.LevelRepository
import com.ripplegrove.progression.*
import org.junit.Assert.*
import org.junit.Test
import java.io.File
import java.nio.file.Files

class SaveAndProgressionTest {

    @Test
    fun `save manager persists atomically to disk and recovers from backup if primary is corrupted`() {
        val tempDir = Files.createTempDirectory("ripple_save_test").toFile()
        try {
            val saveFile = File(tempDir, "ripple_grove_save.json")
            val manager1 = SaveManager(saveFile)

            val level1 = LevelRepository.getCampaignLevel(1)
            val outcome = manager1.recordLevelCompleted(
                level = level1,
                movesUsed = 1,
                starsEarned = 3,
                usedHints = false
            )
            assertTrue(outcome.isFirstCompletion)
            assertEquals(3, outcome.starsEarned)
            assertTrue(manager1.state.flowerPetals > 20)
            assertEquals(2, manager1.state.highestUnlockedLevel)

            // Reload from disk in a new SaveManager instance
            val manager2 = SaveManager(saveFile)
            assertEquals(manager1.state.flowerPetals, manager2.state.flowerPetals)
            assertEquals(2, manager2.state.highestUnlockedLevel)
            assertEquals(3, manager2.state.completedLevels[1]?.starsEarned)

            // Trigger a second save so .bak exists, then corrupt primary file
            manager2.updateSettings { it.copy(languageCode = "tr", reducedMotion = true) }
            saveFile.writeText("{corrupted_json_data", Charsets.UTF_8)

            val managerRecovered = SaveManager(saveFile)
            assertEquals("Must recover state from .bak when primary save is corrupted", 2, managerRecovered.state.highestUnlockedLevel)
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun `schema migration upgrades v1 and v2 save data to current schema cleanly`() {
        val manager = SaveManager(null)
        val oldData = SaveData(
            schemaVersion = 1,
            flowerPetals = 88,
            unlockedCosmetics = emptySet(),
            unlockedSanctuaryElements = emptySet()
        )
        val migrated = manager.migrateIfNeeded(oldData)
        assertEquals(SaveData.CURRENT_SCHEMA_VERSION, migrated.schemaVersion)
        assertEquals(88, migrated.flowerPetals)
        assertTrue(CosmeticItem.ANCIENT_STONE.id in migrated.unlockedCosmetics)
        assertTrue(SanctuaryElement.SPRING_HEART.id in migrated.unlockedSanctuaryElements)
    }

    @Test
    fun `completing levels unlocks regions, sanctuary elements, journal species, hint tokens, and achievements`() {
        val manager = SaveManager(null)
        val initialHints = manager.state.hintTokens

        for (id in 1..10) {
            val lvl = LevelRepository.getCampaignLevel(id)
            manager.recordLevelCompleted(lvl, movesUsed = lvl.parMoves, starsEarned = 3, usedHints = false)
        }

        // 10 levels completed -> Region 2 (Moss Gardens) unlocked!
        assertTrue(manager.isRegionUnlocked(BiomeRegion.MOSS_GARDENS))
        assertTrue(manager.isLevelUnlocked(11))
        // Earned +1 hint token at level 3, 6, 9 -> +3 hint tokens
        assertEquals(initialHints + 3, manager.state.hintTokens)

        // Achievements unlocked: FIRST_AWAKENING, TEN_PUZZLES, PURE_MIND_NO_HINTS, BIOME_RESTORER
        val ach = manager.state.unlockedAchievements
        assertTrue(AchievementDef.FIRST_AWAKENING.id in ach)
        assertTrue(AchievementDef.TEN_PUZZLES.id in ach)
        assertTrue(AchievementDef.PURE_MIND_NO_HINTS.id in ach)
        assertTrue(AchievementDef.BIOME_RESTORER.id in ach)

        // Sanctuary elements unlocked up to 10 completed levels
        val sanc = manager.state.unlockedSanctuaryElements
        assertTrue(SanctuaryElement.EMERALD_PINES.id in sanc)
        assertTrue(SanctuaryElement.SAKURA_PAVILION.id in sanc)
    }

    @Test
    fun `cosmetics can be unlocked and equipped with earned gameplay petals without watching ads`() {
        val manager = SaveManager(null)
        // Complete a few levels to earn plenty of petals
        for (id in 1..4) {
            val lvl = LevelRepository.getCampaignLevel(id)
            manager.recordLevelCompleted(lvl, movesUsed = 1, starsEarned = 3, usedHints = false)
        }
        val petalsBefore = manager.state.flowerPetals
        assertTrue(petalsBefore >= CosmeticItem.MOSSY_JADE.petalCost)

        val unlocked = manager.unlockOrSelectCosmetic(CosmeticItem.MOSSY_JADE)
        assertTrue(unlocked)
        assertEquals(CosmeticItem.MOSSY_JADE.id, manager.state.selectedRingCosmetic)
        assertEquals(petalsBefore - CosmeticItem.MOSSY_JADE.petalCost, manager.state.flowerPetals)
    }

    @Test
    fun `level completion separates base petals from achievement bonus and caps replay farming`() {
        val manager = SaveManager(null)
        val initialPetals = manager.state.flowerPetals
        val level1 = LevelRepository.getCampaignLevel(1)

        // First completion (3 stars, no hints) -> base 27 + FIRST_AWAKENING (15) + PURE_MIND (25) = 67
        val firstOut = manager.recordLevelCompleted(level1, movesUsed = 1, starsEarned = 3, usedHints = false)
        assertEquals(27, firstOut.basePetalsAwarded)
        assertEquals(40, firstOut.achievementPetalsAwarded)
        assertEquals(67, firstOut.petalsAwarded)
        assertEquals(initialPetals + 67, manager.state.flowerPetals)

        // Replays 1 and 2 award +3 appreciation petals each
        val replay1 = manager.recordLevelCompleted(level1, movesUsed = 1, starsEarned = 3, usedHints = false)
        assertEquals(3, replay1.basePetalsAwarded)
        assertEquals(0, replay1.achievementPetalsAwarded)

        val replay2 = manager.recordLevelCompleted(level1, movesUsed = 1, starsEarned = 3, usedHints = false)
        assertEquals(3, replay2.basePetalsAwarded)

        // Replay 3 (completionsCount >= 3) awards 0 petals to prevent infinite farming
        val replay3 = manager.recordLevelCompleted(level1, movesUsed = 1, starsEarned = 3, usedHints = false)
        assertEquals(0, replay3.basePetalsAwarded)
        assertEquals(0, replay3.petalsAwarded)
    }

    @Test
    fun `graphics quality, high contrast mode, and sanctuary layout variant persist accurately`() {
        val manager = SaveManager(null)
        assertEquals(GraphicsQuality.AUTO, manager.state.settings.graphicsQuality)
        assertFalse(manager.state.settings.highContrastMode)
        assertEquals(0, manager.state.sanctuaryLayoutVariant)

        manager.updateSettings { it.copy(graphicsQuality = GraphicsQuality.HIGH, highContrastMode = true) }
        manager.cycleSanctuaryLayout()

        assertEquals(GraphicsQuality.HIGH, manager.state.settings.graphicsQuality)
        assertTrue(manager.state.settings.highContrastMode)
        assertEquals(1, manager.state.sanctuaryLayoutVariant)
    }
}

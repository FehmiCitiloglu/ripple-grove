package com.ripplegrove.progression

import com.ripplegrove.core.BiomeRegion
import com.ripplegrove.core.CreatureSpecies
import com.ripplegrove.core.LevelDefinition
import com.ripplegrove.levels.LevelRepository
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

data class LevelCompletionOutcome(
    val starsEarned: Int,
    val isFirstCompletion: Boolean,
    val petalsAwarded: Int,
    val hintTokenAwarded: Int,
    val newlyDiscoveredIds: List<String>,
    val newlyUnlockedSanctuaryIds: List<String>,
    val newlyUnlockedAchievements: List<AchievementDef>,
    val basePetalsAwarded: Int = petalsAwarded,
    val achievementPetalsAwarded: Int = 0
)

/**
 * Robust local persistence manager with atomic writes, backup fallback, and schema migration.
 */
class SaveManager(
    private val saveFile: File? = null
) {
    private val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = true
        encodeDefaults = true
    }

    var state: SaveData = loadFromDiskOrDefault()
        private set

    fun reload(): SaveData {
        state = loadFromDiskOrDefault()
        return state
    }

    private fun loadFromDiskOrDefault(): SaveData {
        val file = saveFile ?: return SaveData()
        val backupFile = File(file.parentFile, "${file.name}.bak")

        for (candidate in listOf(file, backupFile)) {
            if (candidate.exists() && candidate.length() > 0L) {
                try {
                    val raw = candidate.readText(Charsets.UTF_8)
                    val parsed = json.decodeFromString<SaveData>(raw)
                    return migrateIfNeeded(parsed)
                } catch (_: Exception) {
                    // Try backup or fallback to clean default
                }
            }
        }
        return SaveData()
    }

    fun migrateIfNeeded(data: SaveData): SaveData {
        var migrated = data
        if (migrated.schemaVersion < SaveData.CURRENT_SCHEMA_VERSION) {
            migrated = migrated.copy(
                schemaVersion = SaveData.CURRENT_SCHEMA_VERSION,
                unlockedCosmetics = migrated.unlockedCosmetics + setOf(
                    CosmeticItem.ANCIENT_STONE.id,
                    CosmeticItem.PURE_SPRING.id
                ),
                unlockedSanctuaryElements = migrated.unlockedSanctuaryElements + SanctuaryElement.SPRING_HEART.id
            )
        }
        return migrated
    }

    @Synchronized
    fun persist() {
        val file = saveFile ?: return
        try {
            file.parentFile?.mkdirs()
            val tmpFile = File(file.parentFile, "${file.name}.tmp")
            val backupFile = File(file.parentFile, "${file.name}.bak")

            val serialized = json.encodeToString(state)
            tmpFile.writeText(serialized, Charsets.UTF_8)

            if (file.exists()) {
                file.copyTo(backupFile, overwrite = true)
            }
            if (!tmpFile.renameTo(file)) {
                tmpFile.copyTo(file, overwrite = true)
                tmpFile.delete()
            }
        } catch (_: Exception) {
            // Avoid crashing gameplay if storage is temporarily unavailable
        }
    }

    @Synchronized
    fun updateSettings(transform: (UserSettings) -> UserSettings) {
        state = state.copy(settings = transform(state.settings))
        persist()
    }

    @Synchronized
    fun cycleSanctuaryLayout() {
        state = state.copy(sanctuaryLayoutVariant = (state.sanctuaryLayoutVariant + 1) % 3)
        persist()
    }

    fun isRegionUnlocked(region: BiomeRegion): Boolean {
        if (region == BiomeRegion.FIRST_SPRING) return true
        return state.completedLevels.size >= region.requiredCompletedLevels ||
            state.highestUnlockedLevel > region.index * LevelRepository.LEVELS_PER_REGION
    }

    fun isLevelUnlocked(levelId: Int): Boolean {
        if (levelId <= 1) return true
        val regionIndex = (levelId - 1) / LevelRepository.LEVELS_PER_REGION
        val region = BiomeRegion.fromIndex(regionIndex)
        return levelId <= state.highestUnlockedLevel ||
            state.completedLevels.containsKey(levelId) ||
            (isRegionUnlocked(region) && levelId == regionIndex * LevelRepository.LEVELS_PER_REGION + 1)
    }

    /**
     * Records level completion transactionally, awards petals with explicit base vs achievement breakdown,
     * unlocks sanctuary items, journal entries, and achievements.
     */
    @Synchronized
    fun recordLevelCompleted(
        level: LevelDefinition,
        movesUsed: Int,
        starsEarned: Int,
        usedHints: Boolean,
        epochDay: Long = 0L
    ): LevelCompletionOutcome {
        val existing = state.completedLevels[level.id]
        val isFirst = existing == null && !level.isDailyChallenge
        val previousStars = existing?.starsEarned ?: 0
        val starDelta = (starsEarned - previousStars).coerceAtLeast(0)

        val basePetals = when {
            level.isDailyChallenge -> if (epochDay !in state.completedDailyEpochDays) 35 else 5
            isFirst -> 12 + starsEarned * 5
            starDelta > 0 -> starDelta * 5
            (existing?.completionsCount ?: 0) < 3 -> 3 // Replay appreciation capped at 3 replays per level
            else -> 0
        }

        val updatedRecord = if (existing == null) {
            LevelCompletionRecord(
                levelId = level.id,
                bestMoves = movesUsed,
                starsEarned = starsEarned,
                completionsCount = 1,
                solvedWithoutHints = !usedHints
            )
        } else {
            existing.copy(
                bestMoves = minOf(existing.bestMoves, movesUsed),
                starsEarned = maxOf(existing.starsEarned, starsEarned),
                completionsCount = existing.completionsCount + 1,
                solvedWithoutHints = existing.solvedWithoutHints || !usedHints
            )
        }

        val updatedCompletedMap = if (level.isDailyChallenge) {
            state.completedLevels
        } else {
            state.completedLevels + (level.id to updatedRecord)
        }

        val nextUnlockedLevel = if (!level.isProcedural && !level.isDailyChallenge) {
            maxOf(state.highestUnlockedLevel, (level.id + 1).coerceAtMost(LevelRepository.TOTAL_CAMPAIGN_LEVELS))
        } else {
            state.highestUnlockedLevel
        }

        // Award +1 free gameplay Hint Token every 3 newly completed campaign levels or on Daily Challenge completion
        val completedCountNow = updatedCompletedMap.size
        val hintAwarded = if (
            (isFirst && completedCountNow % 3 == 0) ||
            (level.isDailyChallenge && epochDay !in state.completedDailyEpochDays)
        ) 1 else 0

        // Discoveries: plant species in level + creature unlocks at milestone levels
        val newDiscoveries = mutableListOf<String>()
        val updatedDiscoveries = state.discoveredSpeciesIds.toMutableSet()
        for (p in level.plants) {
            if (updatedDiscoveries.add(p.species.id)) {
                newDiscoveries.add(p.species.id)
            }
        }
        for (creature in CreatureSpecies.entries) {
            if (completedCountNow >= creature.unlockLevel || level.id >= creature.unlockLevel) {
                if (updatedDiscoveries.add(creature.id)) {
                    newDiscoveries.add(creature.id)
                }
            }
        }

        // Persistent Sanctuary Garden unlocks based on completed level count
        val newSanctuary = mutableListOf<String>()
        val updatedSanctuary = state.unlockedSanctuaryElements.toMutableSet()
        for (elem in SanctuaryElement.entries) {
            if (completedCountNow >= elem.requiredCompletedLevels) {
                if (updatedSanctuary.add(elem.id)) {
                    newSanctuary.add(elem.id)
                }
            }
        }

        val updatedDailySet = if (level.isDailyChallenge && epochDay > 0L) {
            state.completedDailyEpochDays + epochDay
        } else {
            state.completedDailyEpochDays
        }

        // Evaluate Achievements
        val newAchievements = mutableListOf<AchievementDef>()
        val updatedAchievements = state.unlockedAchievements.toMutableSet()
        var achievementPetals = 0

        fun tryUnlock(ach: AchievementDef, condition: Boolean) {
            if (condition && updatedAchievements.add(ach.id)) {
                newAchievements.add(ach)
                achievementPetals += ach.petalReward
            }
        }

        tryUnlock(AchievementDef.FIRST_AWAKENING, completedCountNow >= 1)
        tryUnlock(AchievementDef.TEN_PUZZLES, completedCountNow >= 10)
        tryUnlock(AchievementDef.PURE_MIND_NO_HINTS, !usedHints && starsEarned == 3)
        val anyBiomeComplete = BiomeRegion.entries.any { reg ->
            val range = (reg.index * 10 + 1)..((reg.index + 1) * 10)
            range.all { updatedCompletedMap.containsKey(it) }
        }
        tryUnlock(AchievementDef.BIOME_RESTORER, anyBiomeComplete)
        tryUnlock(AchievementDef.BOTANICAL_SCHOLAR, updatedDiscoveries.size >= 6)
        tryUnlock(AchievementDef.DAILY_CARETAKER, updatedDailySet.isNotEmpty())
        tryUnlock(AchievementDef.SANCTUARY_GUARDIAN, updatedSanctuary.size >= 6)

        val totalPetalsAwarded = basePetals + achievementPetals
        val updatedSettings = if (level.id == 1) {
            state.settings.copy(tutorialCompleted = true)
        } else {
            state.settings
        }

        state = state.copy(
            completedLevels = updatedCompletedMap,
            highestUnlockedLevel = nextUnlockedLevel,
            flowerPetals = state.flowerPetals + totalPetalsAwarded,
            hintTokens = state.hintTokens + hintAwarded,
            unlockedSanctuaryElements = updatedSanctuary,
            discoveredSpeciesIds = updatedDiscoveries,
            unlockedAchievements = updatedAchievements,
            completedDailyEpochDays = updatedDailySet,
            settings = updatedSettings
        )
        persist()

        return LevelCompletionOutcome(
            starsEarned = starsEarned,
            isFirstCompletion = isFirst,
            petalsAwarded = totalPetalsAwarded,
            hintTokenAwarded = hintAwarded,
            newlyDiscoveredIds = newDiscoveries,
            newlyUnlockedSanctuaryIds = newSanctuary,
            newlyUnlockedAchievements = newAchievements,
            basePetalsAwarded = basePetals,
            achievementPetalsAwarded = achievementPetals
        )
    }

    @Synchronized
    fun consumeHintToken(): Boolean {
        if (state.hintTokens <= 0) return false
        state = state.copy(hintTokens = state.hintTokens - 1)
        persist()
        return true
    }

    @Synchronized
    fun unlockOrSelectCosmetic(item: CosmeticItem): Boolean {
        if (item.id in state.unlockedCosmetics) {
            state = when (item.category) {
                CosmeticCategory.RING_MATERIAL -> state.copy(selectedRingCosmetic = item.id)
                CosmeticCategory.WATER_SHIMMER -> state.copy(selectedWaterCosmetic = item.id)
            }
            persist()
            return true
        }
        if (state.flowerPetals < item.petalCost) return false
        val newUnlocked = state.unlockedCosmetics + item.id
        state = when (item.category) {
            CosmeticCategory.RING_MATERIAL -> state.copy(
                flowerPetals = state.flowerPetals - item.petalCost,
                unlockedCosmetics = newUnlocked,
                selectedRingCosmetic = item.id
            )
            CosmeticCategory.WATER_SHIMMER -> state.copy(
                flowerPetals = state.flowerPetals - item.petalCost,
                unlockedCosmetics = newUnlocked,
                selectedWaterCosmetic = item.id
            )
        }
        persist()
        return true
    }

    @Synchronized
    fun unlockSanctuaryElementWithPetals(element: SanctuaryElement): Boolean {
        if (element.id in state.unlockedSanctuaryElements) return true
        if (state.flowerPetals < element.optionalPetalUnlockCost) return false
        state = state.copy(
            flowerPetals = state.flowerPetals - element.optionalPetalUnlockCost,
            unlockedSanctuaryElements = state.unlockedSanctuaryElements + element.id
        )
        persist()
        return true
    }

    /**
     * Idempotently applies a verified reward from an opt-in rewarded ad.
     * Prevents duplicate rewards from repeated callbacks or Activity recreation.
     */
    @Synchronized
    fun applyIdempotentAdReward(
        requestId: String,
        petalsDelta: Int = 0,
        hintsDelta: Int = 0,
        unlockSanctuaryId: String? = null
    ): Boolean {
        if (requestId.isBlank() || requestId in state.processedRewardRequestIds) {
            return false
        }
        val updatedSanctuary = if (unlockSanctuaryId != null) {
            state.unlockedSanctuaryElements + unlockSanctuaryId
        } else {
            state.unlockedSanctuaryElements
        }
        state = state.copy(
            flowerPetals = (state.flowerPetals + petalsDelta).coerceAtLeast(0),
            hintTokens = (state.hintTokens + hintsDelta).coerceAtLeast(0),
            unlockedSanctuaryElements = updatedSanctuary,
            processedRewardRequestIds = state.processedRewardRequestIds + requestId
        )
        persist()
        return true
    }
}

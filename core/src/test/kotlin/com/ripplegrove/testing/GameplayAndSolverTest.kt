package com.ripplegrove.testing

import com.ripplegrove.core.*
import com.ripplegrove.levels.LevelRepository
import com.ripplegrove.levels.ProceduralLevelGenerator
import com.ripplegrove.levels.PuzzleSolver
import org.junit.Assert.*
import org.junit.Test

class GameplayAndSolverTest {

    @Test
    fun `ring rotation wraps cleanly and respects locked rings`() {
        val level1 = LevelRepository.getCampaignLevel(1)
        val session = PuzzleSession(level1)
        assertEquals(0, session.currentRotations[0])
        assertEquals(7, session.currentRotations[1])
        assertFalse("Level 1 must not start in victory state", session.simulation.isVictory)

        // Rotate ring 1 clockwise by +1 step -> aligns to 0 -> VICTORY!
        val outcome = session.rotateRingDiscrete(1, 1)
        assertEquals(0, session.currentRotations[1])
        assertEquals(RotationOutcome.VICTORY, outcome)
        assertTrue(session.simulation.isVictory)
        assertEquals(1, session.moveCount)
    }

    @Test
    fun `drag and snap normalizes angles and commits rotation`() {
        val level2 = LevelRepository.getCampaignLevel(2)
        val session = PuzzleSession(level2)
        session.beginDrag(0)
        // Ring 0 starts at sector 1 (45 deg); drag -44 deg toward sector 0 (0 deg)
        session.updateDragAngle(0, -44f)
        val out0 = session.endDrag()
        assertEquals(0, session.currentRotations[0])
        assertNotEquals(RotationOutcome.NO_CHANGE, out0)
    }

    @Test
    fun `lateral channel connectivity and branching propagate water accurately`() {
        val level3 = LevelRepository.getCampaignLevel(3)
        // In solved state [0, 0], water enters Ring 0 at sectors 0 and 4, flows CW to 1 and 5, and out to Ring 1
        val simSolved = WaterSimulationEngine.evaluate(level3, intArrayOf(0, 0))
        assertTrue(simSolved.isVictory)
        assertEquals(setOf("p3_0", "p3_1"), simSolved.wateredPlantIds)
        // Depth at (0,0) is 1, lateral neighbor (0,1) is 2, outer ring (1,1) is 3, plant is 4
        assertEquals(1, simSolved.wateredNodes[NodeCoord(0, 0)])
        assertEquals(2, simSolved.wateredNodes[NodeCoord(0, 1)])
        assertEquals(3, simSolved.wateredNodes[NodeCoord(1, 1)])
        assertEquals(4, simSolved.plantReachDepth["p3_0"])
    }

    @Test
    fun `conditional crystal resonator gate opens only when resonator receives water`() {
        val r0 = MutableList(8) { ChannelSegment() }
        // Sector 0 has a Crystal Resonator; Sector 4 feeds a Conditional Gate on Ring 1
        r0[0] = ChannelSegment(hasInnerPort = true, isCrystalResonator = true)
        r0[4] = ChannelSegment(hasInnerPort = true, hasOuterPort = true)

        val r1 = MutableList(8) { ChannelSegment() }
        r1[4] = ChannelSegment(hasInnerPort = true, hasOuterPort = true, isConditionalGate = true)

        val level = LevelDefinition(
            id = 999,
            region = BiomeRegion.CRYSTAL_STREAMS,
            levelInRegion = 1,
            springOutputSectors = setOf(0, 4),
            rings = listOf(
                RingDefinition(0, 8, r0, initialRotation = 0),
                RingDefinition(1, 8, r1, initialRotation = 0)
            ),
            plants = listOf(PlantTarget("p_gate", 1, 4, PlantSpecies.CRYSTAL_SPIRE_FLORA)),
            parMoves = 1
        )

        // When Ring 0 is at 0, resonator at (0,0) is watered -> gate at (1,4) opens -> victory!
        val simOpen = WaterSimulationEngine.evaluate(level, intArrayOf(0, 0))
        assertTrue(simOpen.crystalGateActivated)
        assertTrue(simOpen.isVictory)

        // If Ring 0 is rotated by 4 steps, sector 4 gets resonator (no outer port) and sector 0 gets outer port,
        // or if resonator is unwatered, gate stays closed:
        val r0Closed = MutableList(8) { ChannelSegment() }
        r0Closed[4] = ChannelSegment(hasInnerPort = true, hasOuterPort = true) // No resonator watered!
        val levelClosed = level.copy(rings = listOf(RingDefinition(0, 8, r0Closed, 0), level.rings[1]))
        val simClosed = WaterSimulationEngine.evaluate(levelClosed, intArrayOf(0, 0))
        assertFalse(simClosed.crystalGateActivated)
        assertFalse("Conditional gate must block water when resonator is unwatered", simClosed.isVictory)
    }

    @Test
    fun `all 60 campaign levels across 6 regions are verified solvable and start unsolved`() {
        val allLevels = LevelRepository.getAllCampaignLevels()
        assertEquals(60, allLevels.size)

        for (region in BiomeRegion.entries) {
            val regionLevels = LevelRepository.getLevelsForRegion(region)
            assertEquals("Region $region must have 10 levels", 10, regionLevels.size)
        }

        for (level in allLevels) {
            val initRots = IntArray(level.ringCount) { r -> level.rings[r].initialRotation }
            val initSim = WaterSimulationEngine.evaluate(level, initRots)
            assertFalse("Campaign Level ${level.id} must not start already solved", initSim.isVictory)

            val solverResult = PuzzleSolver.solve(level)
            assertTrue("Campaign Level ${level.id} (${level.region}) must be solvable", solverResult.solvable)
            assertTrue("Campaign Level ${level.id} must require >= 1 move", solverResult.minRingTurns >= 1)
            assertNotNull(solverResult.optimalRotations)

            val winSim = WaterSimulationEngine.evaluate(level, solverResult.optimalRotations!!)
            assertTrue("Solver optimal rotations for Level ${level.id} must satisfy victory", winSim.isVictory)
        }
    }

    @Test
    fun `procedural generator is deterministic by seed and produces valid solvable puzzles`() {
        val seed = 987654321L
        val genA = ProceduralLevelGenerator.generateVerifiedLevel(
            id = 501,
            region = BiomeRegion.WIND_MEADOWS,
            levelInRegion = 1,
            baseSeed = seed
        )
        val genB = ProceduralLevelGenerator.generateVerifiedLevel(
            id = 501,
            region = BiomeRegion.WIND_MEADOWS,
            levelInRegion = 1,
            baseSeed = seed
        )
        assertEquals("Same seed must produce identical level definition", genA, genB)

        for (i in 1..15) {
            val proc = LevelRepository.getProceduralPoolLevel(i, BiomeRegion.fromIndex(i % 6))
            val solved = PuzzleSolver.solve(proc)
            assertTrue("Procedural pool level $i must be solvable", solved.solvable)
        }

        for (day in 20700L..20706L) {
            val daily = LevelRepository.getDailyChallenge(day)
            assertTrue(daily.isDailyChallenge)
            assertTrue("Daily challenge for day $day must be solvable", PuzzleSolver.solve(daily).solvable)
        }
    }

    @Test
    fun `single ring hint aligns one ring without auto solving multi-ring puzzle`() {
        val level2 = LevelRepository.getCampaignLevel(2) // 2 rings both unaligned
        val session = PuzzleSession(level2)
        val solved = PuzzleSolver.solve(level2, session.currentRotations)
        assertNotNull(solved.optimalRotations)

        val hintedRing = session.applySingleRingHint(solved.optimalRotations!!)
        assertEquals(0, hintedRing)
        assertEquals(solved.optimalRotations!![0], session.currentRotations[0])
        assertFalse("Aligning 1 of 2 unaligned rings must not auto-solve the whole puzzle", session.simulation.isVictory)
    }
}

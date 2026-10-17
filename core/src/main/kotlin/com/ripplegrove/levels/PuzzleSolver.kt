package com.ripplegrove.levels

import com.ripplegrove.core.LevelDefinition
import com.ripplegrove.core.WaterSimulationEngine
import java.util.ArrayDeque

enum class DifficultyTier {
    INTUITIVE,
    SIMPLE,
    INTERMEDIATE,
    ADVANCED,
    MASTER
}

data class SolverResult(
    val solvable: Boolean,
    val minRingTurns: Int,
    val minStepClicks: Int,
    val optimalRotations: IntArray?,
    val solutionCount: Int,
    val statesExplored: Int,
    val difficultyTier: DifficultyTier
)

/**
 * Deterministic Breadth-First Search (BFS) solver and difficulty analyzer for Ripple Grove puzzles.
 */
object PuzzleSolver {

    fun solve(
        level: LevelDefinition,
        startRotations: IntArray = IntArray(level.ringCount) { r ->
            ((level.rings[r].initialRotation % level.sectorCount) + level.sectorCount) % level.sectorCount
        }
    ): SolverResult {
        val ringCount = level.ringCount
        val sectorCount = level.sectorCount

        // Encode rotation state as an Int bitmask (3 bits per ring for sectorCount == 8, up to 8 rings)
        fun encode(rots: IntArray): Int {
            var code = 0
            for (r in 0 until ringCount) {
                code = (code * sectorCount) + ((rots[r] % sectorCount + sectorCount) % sectorCount)
            }
            return code
        }

        fun decode(code: Int): IntArray {
            val out = IntArray(ringCount)
            var temp = code
            for (r in ringCount - 1 downTo 0) {
                out[r] = temp % sectorCount
                temp /= sectorCount
            }
            return out
        }

        val startCode = encode(startRotations)

        // 1. BFS by single-sector step clicks (each click rotates one unlocked ring by +-stepIncrement)
        val stepDist = HashMap<Int, Int>()
        val stepQueue = ArrayDeque<Int>()
        stepDist[startCode] = 0
        stepQueue.addLast(startCode)

        var firstWinCode: Int? = null
        var minStepClicks = Int.MAX_VALUE
        var solutionCount = 0
        var statesExplored = 0

        while (stepQueue.isNotEmpty()) {
            val currCode = stepQueue.removeFirst()
            val currDist = stepDist[currCode] ?: 0
            val currRots = decode(currCode)
            statesExplored++

            val sim = WaterSimulationEngine.evaluate(level, currRots)
            if (sim.isVictory) {
                solutionCount++
                if (firstWinCode == null) {
                    firstWinCode = currCode
                    minStepClicks = currDist
                }
            }

            for (r in 0 until ringCount) {
                val ringDef = level.rings[r]
                if (ringDef.isLocked) continue
                val step = ringDef.stepIncrement
                for (dir in intArrayOf(-1, 1)) {
                    val nextRots = currRots.clone()
                    nextRots[r] = ((currRots[r] + dir * step) % sectorCount + sectorCount) % sectorCount
                    val nextCode = encode(nextRots)
                    if (!stepDist.containsKey(nextCode)) {
                        stepDist[nextCode] = currDist + 1
                        stepQueue.addLast(nextCode)
                    }
                }
            }
        }

        if (firstWinCode == null) {
            return SolverResult(
                solvable = false,
                minRingTurns = -1,
                minStepClicks = -1,
                optimalRotations = null,
                solutionCount = 0,
                statesExplored = statesExplored,
                difficultyTier = DifficultyTier.MASTER
            )
        }

        // Find the winning state that minimizes ring turns (number of rings whose rotation differs from startRotations),
        // breaking ties by minimum step clicks.
        var bestWinRots: IntArray = decode(firstWinCode)
        var bestRingTurns = Int.MAX_VALUE
        var bestStepsForTurn = Int.MAX_VALUE

        for ((code, steps) in stepDist) {
            val candidateRots = decode(code)
            if (WaterSimulationEngine.evaluate(level, candidateRots).isVictory) {
                var ringTurns = 0
                for (r in 0 until ringCount) {
                    if (candidateRots[r] != startRotations[r]) ringTurns++
                }
                if (ringTurns < bestRingTurns || (ringTurns == bestRingTurns && steps < bestStepsForTurn)) {
                    bestRingTurns = ringTurns
                    bestStepsForTurn = steps
                    bestWinRots = candidateRots
                }
            }
        }

        val tier = when {
            ringCount <= 2 && minStepClicks <= 3 -> DifficultyTier.INTUITIVE
            ringCount <= 3 && minStepClicks <= 5 -> DifficultyTier.SIMPLE
            ringCount <= 3 || minStepClicks <= 7 -> DifficultyTier.INTERMEDIATE
            ringCount == 4 && minStepClicks <= 10 -> DifficultyTier.ADVANCED
            else -> DifficultyTier.MASTER
        }

        return SolverResult(
            solvable = true,
            minRingTurns = bestRingTurns,
            minStepClicks = minStepClicks,
            optimalRotations = bestWinRots,
            solutionCount = solutionCount,
            statesExplored = statesExplored,
            difficultyTier = tier
        )
    }
}

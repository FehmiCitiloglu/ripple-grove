package com.ripplegrove.core

import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Manages the active state of a single puzzle level, separating discrete logical rotation states
 * and deterministic graph evaluation from continuous visual interpolation and bloom animations.
 */
class PuzzleSession(
    val level: LevelDefinition
) {
    val ringCount: Int = level.ringCount
    val sectorCount: Int = level.sectorCount
    val degreesPerSector: Float = 360f / sectorCount.toFloat()

    val currentRotations: IntArray = IntArray(ringCount) { r ->
        ((level.rings[r].initialRotation % sectorCount) + sectorCount) % sectorCount
    }

    /** Continuous visual angle in degrees for smooth dragging & easing toward target sector. */
    val visualAnglesDeg: FloatArray = FloatArray(ringCount) { r ->
        currentRotations[r] * degreesPerSector
    }

    /** Target visual angle in degrees when not actively dragged. */
    val targetAnglesDeg: FloatArray = FloatArray(ringCount) { r ->
        currentRotations[r] * degreesPerSector
    }

    var activeDraggedRing: Int = -1
        private set

    var moveCount: Int = 0
        private set

    var hintsUsedCount: Int = 0
        private set

    var lastHintedRing: Int = -1
        private set

    var elapsedSeconds: Float = 0f
        private set

    var simulation: WaterSimulationResult = WaterSimulationEngine.evaluate(level, currentRotations)
        private set

    /** Tracks visual water propagation depth (animates smoothly from 0f to simulation.maxDepth). */
    var visualWaterDepthProgress: Float = simulation.maxDepth.toFloat()
        private set

    /** Per-plant bloom animation progress (0f = dormant, 1f = full bloom). */
    val plantBloomProgress: FloatArray = FloatArray(level.plants.size) { idx ->
        if (level.plants[idx].id in simulation.wateredPlantIds) 1f else 0f
    }

    /** Overall victory celebration timer (0f until victory achieved, then counts up). */
    var victoryTimer: Float = 0f
        private set

    var victoryTriggered: Boolean = simulation.isVictory
        private set

    /**
     * Rotates [ringIndex] by [deltaSteps] (positive = clockwise, negative = counter-clockwise).
     * Returns true if the rotation changed and resulted in new water connections.
     */
    fun rotateRingDiscrete(ringIndex: Int, deltaSteps: Int): RotationOutcome {
        if (ringIndex !in 0 until ringCount) return RotationOutcome.NO_CHANGE
        val ringDef = level.rings[ringIndex]
        if (ringDef.isLocked || deltaSteps == 0) return RotationOutcome.NO_CHANGE

        val step = deltaSteps * ringDef.stepIncrement
        val oldRot = currentRotations[ringIndex]
        val newRot = ((oldRot + step) % sectorCount + sectorCount) % sectorCount
        if (newRot == oldRot) return RotationOutcome.NO_CHANGE

        return commitRingRotation(ringIndex, newRot)
    }

    /**
     * Begins a continuous drag gesture on [ringIndex].
     */
    fun beginDrag(ringIndex: Int) {
        if (ringIndex in 0 until ringCount && !level.rings[ringIndex].isLocked && !victoryTriggered) {
            activeDraggedRing = ringIndex
        }
    }

    /**
     * Updates the continuous visual angle of [ringIndex] during a finger drag.
     * Returns true if the drag crossed a sector boundary (for gentle tick haptics/audio).
     */
    fun updateDragAngle(ringIndex: Int, deltaDegrees: Float): Boolean {
        if (ringIndex != activeDraggedRing || ringIndex !in 0 until ringCount) return false
        val prevNearestSector = nearestSectorForAngle(visualAnglesDeg[ringIndex])
        visualAnglesDeg[ringIndex] = normalizeDegrees(visualAnglesDeg[ringIndex] + deltaDegrees)
        val newNearestSector = nearestSectorForAngle(visualAnglesDeg[ringIndex])
        return newNearestSector != prevNearestSector
    }

    /**
     * Releases the dragged ring, snapping to the nearest valid rotational position and updating simulation.
     */
    fun endDrag(): RotationOutcome {
        val ringIndex = activeDraggedRing
        activeDraggedRing = -1
        if (ringIndex !in 0 until ringCount) return RotationOutcome.NO_CHANGE

        val ringDef = level.rings[ringIndex]
        val rawSector = nearestSectorForAngle(visualAnglesDeg[ringIndex])
        val validSector = if (ringDef.stepIncrement > 1) {
            ((rawSector.toFloat() / ringDef.stepIncrement).roundToInt() * ringDef.stepIncrement) % sectorCount
        } else {
            rawSector
        }

        targetAnglesDeg[ringIndex] = validSector * degreesPerSector
        return commitRingRotation(ringIndex, validSector)
    }

    private fun commitRingRotation(ringIndex: Int, newRot: Int): RotationOutcome {
        val oldRot = currentRotations[ringIndex]
        targetAnglesDeg[ringIndex] = newRot * degreesPerSector
        if (newRot == oldRot) {
            return RotationOutcome.NO_CHANGE
        }

        val previousEdges = simulation.connectedEdges
        val previousPlants = simulation.wateredPlantIds
        currentRotations[ringIndex] = newRot
        moveCount++

        simulation = WaterSimulationEngine.evaluate(level, currentRotations)
        // Animate water surge from depth 0 outward
        visualWaterDepthProgress = 0.25f

        val gainedNewEdges = (simulation.connectedEdges - previousEdges).isNotEmpty()
        val gainedNewPlants = (simulation.wateredPlantIds - previousPlants).isNotEmpty()

        if (simulation.isVictory && !victoryTriggered) {
            victoryTriggered = true
            victoryTimer = 0.001f
            return RotationOutcome.VICTORY
        }
        if (gainedNewPlants) return RotationOutcome.PLANT_WATERED
        if (gainedNewEdges) return RotationOutcome.CHANNEL_CONNECTED
        return RotationOutcome.ROTATED
    }

    /**
     * Reveals and aligns ONE unaligned ring using [optimalRotations] from the puzzle solver.
     * Does not automatically solve the entire puzzle if multiple rings remain unaligned.
     */
    fun applySingleRingHint(optimalRotations: IntArray): Int {
        for (r in 0 until ringCount) {
            if (!level.rings[r].isLocked && currentRotations[r] != optimalRotations[r]) {
                hintsUsedCount++
                lastHintedRing = r
                commitRingRotation(r, optimalRotations[r])
                return r
            }
        }
        return -1
    }

    /**
     * Resets the puzzle back to its initial rotation state.
     */
    fun reset() {
        for (r in 0 until ringCount) {
            currentRotations[r] = ((level.rings[r].initialRotation % sectorCount) + sectorCount) % sectorCount
            visualAnglesDeg[r] = currentRotations[r] * degreesPerSector
            targetAnglesDeg[r] = visualAnglesDeg[r]
        }
        activeDraggedRing = -1
        moveCount = 0
        lastHintedRing = -1
        victoryTriggered = false
        victoryTimer = 0f
        simulation = WaterSimulationEngine.evaluate(level, currentRotations)
        visualWaterDepthProgress = simulation.maxDepth.toFloat()
        for (i in plantBloomProgress.indices) {
            plantBloomProgress[i] = if (level.plants[i].id in simulation.wateredPlantIds) 1f else 0f
        }
    }

    /**
     * Advances smooth visual interpolation (ring snap easing, water surge depth, sequential plant blooming).
     */
    fun update(deltaSec: Float, reducedMotion: Boolean = false) {
        val dt = deltaSec.coerceIn(0f, 0.1f)
        if (!victoryTriggered) {
            elapsedSeconds += dt
        } else {
            victoryTimer += dt
        }

        // Smooth angular easing for non-dragged rings
        val easeSpeed = if (reducedMotion) 28f else 14f
        for (r in 0 until ringCount) {
            if (r != activeDraggedRing) {
                val diff = shortestAngleDiffDeg(visualAnglesDeg[r], targetAnglesDeg[r])
                if (abs(diff) < 0.15f) {
                    visualAnglesDeg[r] = targetAnglesDeg[r]
                } else {
                    visualAnglesDeg[r] = normalizeDegrees(visualAnglesDeg[r] + diff * (dt * easeSpeed).coerceAtMost(1f))
                }
            }
        }

        // Advance water propagation wave along BFS depth
        val targetDepth = simulation.maxDepth.toFloat().coerceAtLeast(1f)
        val flowSpeed = if (reducedMotion) 30f else if (victoryTriggered) 11f else 8.5f
        if (visualWaterDepthProgress < targetDepth) {
            visualWaterDepthProgress = (visualWaterDepthProgress + dt * flowSpeed).coerceAtMost(targetDepth)
        }

        // Update sequential plant bloom animations
        for (i in level.plants.indices) {
            val plant = level.plants[i]
            val reachDepth = simulation.plantReachDepth[plant.id]
            val isWateredAndReached = reachDepth != null && visualWaterDepthProgress >= reachDepth.toFloat() - 0.3f
            val targetBloom = if (isWateredAndReached) 1f else 0f
            val bloomSpeed = if (reducedMotion) 10f else 3.2f
            if (plantBloomProgress[i] < targetBloom) {
                plantBloomProgress[i] = (plantBloomProgress[i] + dt * bloomSpeed).coerceAtMost(1f)
            } else if (plantBloomProgress[i] > targetBloom) {
                plantBloomProgress[i] = (plantBloomProgress[i] - dt * bloomSpeed).coerceAtLeast(0f)
            }
        }
    }

    /**
     * Calculates star rating (1..3) based on move efficiency relative to par.
     */
    fun calculateStarsEarned(): Int {
        if (!simulation.isVictory) return 0
        return when {
            moveCount <= level.parMoves -> 3
            moveCount <= level.parMoves + 2 -> 2
            else -> 1
        }
    }

    private fun nearestSectorForAngle(angleDeg: Float): Int {
        val norm = normalizeDegrees(angleDeg)
        return ((norm / degreesPerSector).roundToInt() % sectorCount + sectorCount) % sectorCount
    }

    companion object {
        fun normalizeDegrees(deg: Float): Float {
            var d = deg % 360f
            if (d < 0f) d += 360f
            return d
        }

        fun shortestAngleDiffDeg(fromDeg: Float, toDeg: Float): Float {
            var diff = (toDeg - fromDeg) % 360f
            if (diff > 180f) diff -= 360f
            if (diff < -180f) diff += 360f
            return diff
        }
    }
}

enum class RotationOutcome {
    NO_CHANGE,
    ROTATED,
    CHANNEL_CONNECTED,
    PLANT_WATERED,
    VICTORY
}

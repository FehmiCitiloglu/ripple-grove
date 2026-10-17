package com.ripplegrove.core

import java.util.ArrayDeque

/**
 * Immutable snapshot of the deterministic water flow graph evaluation for a given ring alignment.
 */
data class WaterSimulationResult(
    val wateredNodes: Map<NodeCoord, Int>,
    val connectedEdges: Set<FlowEdge>,
    val wateredPlantIds: Set<String>,
    val plantReachDepth: Map<String, Int>,
    val crystalGateActivated: Boolean,
    val windBonusTriggered: Boolean,
    val isVictory: Boolean,
    val allBonusPlantsWatered: Boolean,
    val maxDepth: Int
)

/**
 * Deterministic graph-based water simulation engine.
 *
 * Evaluates channel connectivity across concentric rings starting from the central water spring.
 * Supports two-pass evaluation when conditional Crystal Gates (Region 3+) are present:
 * Pass 1 propagates water through standard channels; if a Crystal Resonator node is watered,
 * Pass 2 unlocks conditional gates and completes propagation.
 */
object WaterSimulationEngine {

    fun evaluate(level: LevelDefinition, currentRotations: IntArray): WaterSimulationResult {
        require(currentRotations.size == level.ringCount) {
            "Expected ${level.ringCount} ring rotations, got ${currentRotations.size}"
        }

        // First pass: conditional gates closed
        val pass1 = runBfs(level, currentRotations, allowConditionalGates = false)
        if (!pass1.crystalGateActivated) {
            return pass1
        }
        // Second pass: a Crystal Resonator received water, so conditional gates open!
        return runBfs(level, currentRotations, allowConditionalGates = true)
    }

    private fun runBfs(
        level: LevelDefinition,
        rotations: IntArray,
        allowConditionalGates: Boolean
    ): WaterSimulationResult {
        val sectorCount = level.sectorCount
        val ringCount = level.ringCount
        val wateredNodes = LinkedHashMap<NodeCoord, Int>()
        val connectedEdges = LinkedHashSet<FlowEdge>()
        val queue = ArrayDeque<NodeCoord>()
        var crystalActivated = false
        var windTriggered = false

        fun canEnterSegment(seg: ChannelSegment): Boolean {
            if (seg.isEmpty) return false
            if (seg.isConditionalGate && !allowConditionalGates) return false
            return true
        }

        // Seed BFS from Central Spring into Ring 0
        if (ringCount > 0) {
            val ring0 = level.rings[0]
            val rot0 = rotations[0]
            for (springSector in level.springOutputSectors) {
                val seg0 = ring0.segmentAtWorldSector(springSector, rot0)
                if (seg0.hasInnerPort && canEnterSegment(seg0)) {
                    val startNode = NodeCoord(0, springSector)
                    if (wateredNodes.putIfAbsent(startNode, 1) == null) {
                        queue.addLast(startNode)
                        connectedEdges.add(FlowEdge(-1, springSector, 0, springSector))
                        if (seg0.isCrystalResonator) crystalActivated = true
                        if (seg0.hasWindPollination) windTriggered = true
                    }
                }
            }
        }

        while (queue.isNotEmpty()) {
            val current = queue.removeFirst()
            val depth = wateredNodes[current] ?: 1
            val r = current.ringIndex
            val s = current.worldSector
            val currentRing = level.rings[r]
            val currentSeg = currentRing.segmentAtWorldSector(s, rotations[r])

            // 1. Lateral Clockwise connection on same ring
            if (currentSeg.connectsCw) {
                val cwSector = (s + 1) % sectorCount
                val cwSeg = currentRing.segmentAtWorldSector(cwSector, rotations[r])
                if (cwSeg.connectsCcw && canEnterSegment(cwSeg)) {
                    val nextNode = NodeCoord(r, cwSector)
                    connectedEdges.add(FlowEdge(r, s, r, cwSector))
                    if (wateredNodes.putIfAbsent(nextNode, depth + 1) == null) {
                        queue.addLast(nextNode)
                        if (cwSeg.isCrystalResonator) crystalActivated = true
                        if (cwSeg.hasWindPollination) windTriggered = true
                    }
                }
            }

            // 2. Lateral Counter-Clockwise connection on same ring
            if (currentSeg.connectsCcw) {
                val ccwSector = (s - 1 + sectorCount) % sectorCount
                val ccwSeg = currentRing.segmentAtWorldSector(ccwSector, rotations[r])
                if (ccwSeg.connectsCw && canEnterSegment(ccwSeg)) {
                    val nextNode = NodeCoord(r, ccwSector)
                    connectedEdges.add(FlowEdge(r, s, r, ccwSector))
                    if (wateredNodes.putIfAbsent(nextNode, depth + 1) == null) {
                        queue.addLast(nextNode)
                        if (ccwSeg.isCrystalResonator) crystalActivated = true
                        if (ccwSeg.hasWindPollination) windTriggered = true
                    }
                }
            }

            // 3. Radial Outward connection to ring r + 1
            if (currentSeg.hasOuterPort && r + 1 < ringCount) {
                val outerRing = level.rings[r + 1]
                val outerSeg = outerRing.segmentAtWorldSector(s, rotations[r + 1])
                if (outerSeg.hasInnerPort && canEnterSegment(outerSeg)) {
                    val nextNode = NodeCoord(r + 1, s)
                    connectedEdges.add(FlowEdge(r, s, r + 1, s))
                    if (wateredNodes.putIfAbsent(nextNode, depth + 1) == null) {
                        queue.addLast(nextNode)
                        if (outerSeg.isCrystalResonator) crystalActivated = true
                        if (outerSeg.hasWindPollination) windTriggered = true
                    }
                }
            }

            // 4. Radial Inward connection to ring r - 1
            if (currentSeg.hasInnerPort && r - 1 >= 0) {
                val innerRing = level.rings[r - 1]
                val innerSeg = innerRing.segmentAtWorldSector(s, rotations[r - 1])
                if (innerSeg.hasOuterPort && canEnterSegment(innerSeg)) {
                    val nextNode = NodeCoord(r - 1, s)
                    connectedEdges.add(FlowEdge(r, s, r - 1, s))
                    if (wateredNodes.putIfAbsent(nextNode, depth + 1) == null) {
                        queue.addLast(nextNode)
                        if (innerSeg.isCrystalResonator) crystalActivated = true
                        if (innerSeg.hasWindPollination) windTriggered = true
                    }
                }
            }
        }

        // Evaluate plant root irrigation
        val wateredPlants = LinkedHashSet<String>()
        val plantDepths = LinkedHashMap<String, Int>()
        for (plant in level.plants) {
            val node = NodeCoord(plant.ringIndex, plant.worldSector)
            val nodeDepth = wateredNodes[node]
            if (nodeDepth != null) {
                val seg = level.rings[plant.ringIndex].segmentAtWorldSector(
                    plant.worldSector,
                    rotations[plant.ringIndex]
                )
                if (seg.hasOuterPort) {
                    wateredPlants.add(plant.id)
                    plantDepths[plant.id] = nodeDepth + 1
                    connectedEdges.add(
                        FlowEdge(plant.ringIndex, plant.worldSector, plant.ringIndex + 1, plant.worldSector)
                    )
                }
            }
        }

        val requiredIds = level.requiredPlants.map { it.id }
        val isVictory = requiredIds.isNotEmpty() && requiredIds.all { it in wateredPlants }
        val allBonus = level.plants.all { it.id in wateredPlants }
        val maxDepth = (wateredNodes.values.maxOrNull() ?: 0) + (if (wateredPlants.isNotEmpty()) 1 else 0)

        return WaterSimulationResult(
            wateredNodes = wateredNodes,
            connectedEdges = connectedEdges,
            wateredPlantIds = wateredPlants,
            plantReachDepth = plantDepths,
            crystalGateActivated = crystalActivated,
            windBonusTriggered = windTriggered,
            isVictory = isVictory,
            allBonusPlantsWatered = allBonus,
            maxDepth = maxDepth
        )
    }
}

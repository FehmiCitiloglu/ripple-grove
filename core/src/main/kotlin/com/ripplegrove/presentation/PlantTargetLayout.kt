package com.ripplegrove.presentation

import com.ripplegrove.core.PlantTarget
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** Shared shoreline geometry for drawing targets and inspecting them by touch. */
object PlantTargetLayout {
    const val ORBIT_RADIUS = 280f
    const val PAD_RADIUS = 36f
    const val HIT_RADIUS = 44f
    const val BADGE_ORBIT_RADIUS = ORBIT_RADIUS + 46f
    const val BADGE_RADIUS = 14f
    private const val BADGE_HIT_RADIUS = 24f
    const val RING_TOUCH_OUTER_RADIUS = 244f

    fun plantX(centerX: Float, worldSector: Int, sectorCount: Int, zoom: Float = 1f): Float =
        centerX + sin(sectorAngle(worldSector, sectorCount)).toFloat() * ORBIT_RADIUS * zoom

    fun plantY(centerY: Float, worldSector: Int, sectorCount: Int, zoom: Float = 1f): Float =
        centerY + cos(sectorAngle(worldSector, sectorCount)).toFloat() * ORBIT_RADIUS * zoom

    fun badgeX(centerX: Float, worldSector: Int, sectorCount: Int, zoom: Float = 1f): Float =
        centerX + sin(sectorAngle(worldSector, sectorCount)).toFloat() * BADGE_ORBIT_RADIUS * zoom

    fun badgeY(centerY: Float, worldSector: Int, sectorCount: Int, zoom: Float = 1f): Float =
        centerY + cos(sectorAngle(worldSector, sectorCount)).toFloat() * BADGE_ORBIT_RADIUS * zoom

    /**
     * Returns the nearest touched plant, or -1. The forgiving target includes the
     * visible canopy and status badge, but always gives the ring controls priority.
     */
    fun findPlantAt(
        plants: List<PlantTarget>,
        sectorCount: Int,
        centerX: Float,
        centerY: Float,
        touchX: Float,
        touchY: Float
    ): Int {
        val fromCenterX = touchX - centerX
        val fromCenterY = touchY - centerY
        // Unprojected float coordinates can round a point on the ring outwards.
        val ringGuardRadius = RING_TOUCH_OUTER_RADIUS + 0.001f
        if (fromCenterX * fromCenterX + fromCenterY * fromCenterY <=
            ringGuardRadius * ringGuardRadius
        ) return -1

        var nearestIndex = -1
        var nearestDistanceSquared = Float.POSITIVE_INFINITY
        for (index in plants.indices) {
            val plant = plants[index]
            val dx = touchX - plantX(centerX, plant.worldSector, sectorCount)
            val dy = touchY - plantY(centerY, plant.worldSector, sectorCount)
            val distanceSquared = dx * dx + dy * dy
            val badgeDx = touchX - badgeX(centerX, plant.worldSector, sectorCount)
            val badgeDy = touchY - badgeY(centerY, plant.worldSector, sectorCount)
            val onBadge = badgeDx * badgeDx + badgeDy * badgeDy <= BADGE_HIT_RADIUS * BADGE_HIT_RADIUS
            val onCanopy = abs(dx) <= HIT_RADIUS && dy in -32f..70f
            if ((distanceSquared <= HIT_RADIUS * HIT_RADIUS || onCanopy || onBadge) &&
                distanceSquared < nearestDistanceSquared
            ) {
                nearestIndex = index
                nearestDistanceSquared = distanceSquared
            }
        }
        return nearestIndex
    }

    private fun sectorAngle(worldSector: Int, sectorCount: Int): Double {
        require(sectorCount > 0) { "A plant layout needs at least one sector" }
        return worldSector * (2.0 * PI / sectorCount)
    }
}

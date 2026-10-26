package com.ripplegrove.testing

import com.ripplegrove.core.PlantTarget
import com.ripplegrove.presentation.PlantTargetLayout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

class PlantTargetLayoutTest {
    private val centerX = 360f
    private val centerY = 640f

    @Test
    fun `shoreline positions use clockwise sectors from north`() {
        assertEquals(360f, PlantTargetLayout.plantX(centerX, 0, 24), 0.001f)
        assertEquals(920f, PlantTargetLayout.plantY(centerY, 0, 24), 0.001f)
        assertEquals(640f, PlantTargetLayout.plantX(centerX, 6, 24), 0.001f)
        assertEquals(640f, PlantTargetLayout.plantY(centerY, 6, 24), 0.001f)
        assertEquals(360f, PlantTargetLayout.plantY(centerY, 12, 24), 0.001f)
        assertEquals(80f, PlantTargetLayout.plantX(centerX, 18, 24), 0.001f)
    }

    @Test
    fun `all targets and status badges fit portrait canvas even at victory zoom`() {
        for (sector in 0 until 24) {
            val x = PlantTargetLayout.plantX(centerX, sector, 24, 1.03f)
            val badgeX = PlantTargetLayout.badgeX(centerX, sector, 24, 1.03f)
            assertTrue("Plant $sector must leave room for a 120 unit sprite", x - 60f >= 0f && x + 60f <= 720f)
            assertTrue("Badge $sector must fit", badgeX - PlantTargetLayout.BADGE_RADIUS >= 0f &&
                badgeX + PlantTargetLayout.BADGE_RADIUS <= 720f)
        }
    }

    @Test
    fun `ring gestures are never captured by nearby plants or badges`() {
        val plants = (0 until 24).map { plant(it) }
        for (degrees in 0 until 360) {
            val angle = degrees * PI / 180.0
            for (radius in listOf(0f, 52f, 180f, 236f, 244f)) {
                val x = centerX + sin(angle).toFloat() * radius
                val y = centerY + cos(angle).toFloat() * radius
                assertEquals("Ring touch at $degrees degrees and radius $radius", -1,
                    hit(plants, x, y))
            }
        }
    }

    @Test
    fun `a small plant has a generous touch area including its upper canopy`() {
        val plants = listOf(plant(6))
        assertEquals(0, hit(plants, 640f, 640f))
        assertEquals(0, hit(plants, 684f, 640f))
        assertEquals(0, hit(plants, 640f, 710f))
        assertEquals(0, hit(plants, 684f, 690f))
        assertEquals(-1, hit(plants, 685f, 690f))
        assertEquals(-1, hit(plants, 640f, 711f))
    }

    @Test
    fun `outward status badges are selectable on every side of the island`() {
        val plants = listOf(plant(0), plant(6), plant(12), plant(18))
        val centers = listOf(360f to 966f, 686f to 640f, 360f to 314f, 34f to 640f)
        centers.forEachIndexed { index, (x, y) ->
            assertEquals("Badge $index", index, hit(plants, x, y))
        }
        assertEquals("Badge touch includes padding outside its visible circle", 1,
            hit(plants, 710f, 640f))
        assertEquals("Outside badge padding should miss", -1,
            hit(plants, 711f, 640f))
    }

    @Test
    fun `overlapping touch areas select the closer target in dense levels`() {
        val plants = listOf(plant(0), plant(1))
        assertEquals(1, hit(plants, 402f, 915f))
        assertEquals(0, hit(plants, 390f, 915f))
        assertEquals(0, hit(plants.reversed(), 402f, 915f))
    }

    @Test
    fun `empty shoreline and distant decorations are not selectable`() {
        assertEquals(-1, hit(emptyList(), 640f, 640f))
        assertEquals(-1, hit(listOf(plant(0)), 640f, 640f))
        assertEquals(-1, hit(listOf(plant(0)), 360f, 1100f))
    }

    private fun plant(sector: Int) = PlantTarget("p$sector", 2, sector)

    private fun hit(plants: List<PlantTarget>, x: Float, y: Float): Int =
        PlantTargetLayout.findPlantAt(plants, 24, centerX, centerY, x, y)
}

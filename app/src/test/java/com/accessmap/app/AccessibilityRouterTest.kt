package com.accessmap.app

import com.accessmap.app.routing.AccessibilityRouter
import com.accessmap.app.routing.CampusEdge
import com.accessmap.app.routing.CampusGraph
import com.accessmap.app.routing.CampusNode
import com.accessmap.app.routing.SurfaceType
import com.accessmap.app.ui.bearingToCardinal
import com.accessmap.app.ui.bearingToFullDirection
import com.accessmap.app.ui.calculateBearingDegrees
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AccessibilityRouterTest {

    private fun sampleGraph(): CampusGraph {
        val nodes = listOf(
            CampusNode("A", "Main Gate", 31.2500, 75.7000),
            CampusNode("B", "Stair Shortcut", 31.2510, 75.7010, hasRamp = false, stairCount = 15),
            CampusNode("C", "Ramp Walkway", 31.2510, 75.7020),
            CampusNode("D", "Detour Walkway", 31.2515, 75.7030),
            CampusNode("E", "Central Library", 31.2520, 75.7020),
            CampusNode("ISOLATED", "Isolated Block", 31.2590, 75.7090)
        )
        val edges = listOf(
            // Short path A -> B -> E has stairs
            CampusEdge("A", "B", distance = 50.0, hasStairs = true, slope = 0.0, surface = SurfaceType.PAVED, wheelchairAccessible = false),
            CampusEdge("B", "E", distance = 50.0, hasStairs = false, slope = 0.0, surface = SurfaceType.PAVED, wheelchairAccessible = true),
            // Step-free path A -> C -> E
            CampusEdge("A", "C", distance = 120.0, hasStairs = false, slope = 2.0, surface = SurfaceType.PAVED, wheelchairAccessible = true),
            CampusEdge("C", "E", distance = 120.0, hasStairs = false, slope = 1.0, surface = SurfaceType.PAVED, wheelchairAccessible = true),
            // Detour A -> D -> E (used when C has an active hazard)
            CampusEdge("A", "D", distance = 200.0, hasStairs = false, slope = 2.0, surface = SurfaceType.PAVED, wheelchairAccessible = true),
            CampusEdge("D", "E", distance = 200.0, hasStairs = false, slope = 2.0, surface = SurfaceType.PAVED, wheelchairAccessible = true)
        )
        return CampusGraph(nodes, edges)
    }

    @Test
    fun `step-free routing skips stair edges and picks ramp walkway`() {
        val router = AccessibilityRouter(sampleGraph())
        val result = router.findAccessibleRoute("A", "E")

        assertNotNull(result)
        assertEquals(listOf("A", "C", "E"), result!!.path)
        assertTrue(result.edges.all { it.wheelchairAccessible && !it.hasStairs })
    }

    @Test
    fun `shortest routing picks shorter path even when stairs exist`() {
        val router = AccessibilityRouter(sampleGraph())
        val result = router.findNormalRoute("A", "E")

        assertNotNull(result)
        assertEquals(listOf("A", "B", "E"), result!!.path)
        assertEquals(100.0, result.totalDistanceMeters, 0.01)
    }

    @Test
    fun `hazard-aware routing detours around blocked node`() {
        val router = AccessibilityRouter(sampleGraph())
        val result = router.findAccessibleRoute("A", "E", blockedNodeIds = setOf("C"))

        assertNotNull(result)
        assertEquals(listOf("A", "D", "E"), result!!.path)
        assertTrue(result.avoidedHazards)
        assertFalse("C" in result.path)
    }

    @Test
    fun `unreachable destination returns null`() {
        val router = AccessibilityRouter(sampleGraph())
        assertNull(router.findAccessibleRoute("A", "ISOLATED"))
    }

    @Test
    fun `compass bearing calculates cardinal directions accurately`() {
        val north = calculateBearingDegrees(31.2500, 75.7000, 31.2600, 75.7000)
        assertEquals("N", bearingToCardinal(north))
        assertEquals("North", bearingToFullDirection(north))

        val east = calculateBearingDegrees(31.2500, 75.7000, 31.2500, 75.7100)
        assertEquals("E", bearingToCardinal(east))
        assertEquals("East", bearingToFullDirection(east))
    }
}

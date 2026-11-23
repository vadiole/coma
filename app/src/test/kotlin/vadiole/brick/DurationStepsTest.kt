package vadiole.brick

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import vadiole.brick.ui.common.DurationSteps
import vadiole.brick.ui.common.Tier

class DurationStepsTest {
    @Test
    fun fineMovesByFive() {
        assertEquals(100, DurationSteps.next(95, Tier.Fine, 1))
        assertEquals(110, DurationSteps.next(115, Tier.Fine, -1))
    }

    @Test
    fun coarserTiersGoToTheNextGridValueFirst() {
        assertEquals(105, DurationSteps.next(95, Tier.Coarse, 1))
        assertEquals(120, DurationSteps.next(95, Tier.Fast, 1))
        assertEquals(90, DurationSteps.next(95, Tier.Coarse, -1))
        assertEquals(120, DurationSteps.next(135, Tier.Fast, -1))
    }

    @Test
    fun rangeGatesKeepShortDurationsFine() {
        assertEquals(10, DurationSteps.next(5, Tier.Coarse, 1))
        assertEquals(30, DurationSteps.next(25, Tier.Coarse, 1))
        assertEquals(45, DurationSteps.next(30, Tier.Fast, 1))
        assertEquals(105, DurationSteps.next(120, Tier.Fast, -1))
        assertEquals(25, DurationSteps.next(30, Tier.Coarse, -1))
        assertEquals(Tier.Coarse, DurationSteps.gate(120, Tier.Fast, -1))
    }

    @Test
    fun endsHold() {
        assertEquals(5, DurationSteps.next(5, Tier.Fine, -1))
        assertEquals(1440, DurationSteps.next(1440, Tier.Fast, 1))
        assertEquals(1440, DurationSteps.next(1435, Tier.Fast, 1))
    }

    @Test
    fun labelsFollowTheProducingTier() {
        assertTrue(DurationSteps.isLabelled(45, Tier.Fine))
        assertFalse(DurationSteps.isLabelled(45, Tier.Coarse))
        assertTrue(DurationSteps.isLabelled(120, Tier.Coarse))
        assertFalse(DurationSteps.isLabelled(120, Tier.Fast))
        assertTrue(DurationSteps.isLabelled(480, Tier.Fast))
    }

    @Test
    fun coarseFlingLandsOnANearbyStopAhead() {
        assertEquals(240, DurationSteps.coarseTarget(180, 1, 3))
        assertEquals(180, DurationSteps.coarseTarget(60, 1, 9))
        assertEquals(240, DurationSteps.coarseTarget(60, 1, 10))
        assertEquals(180, DurationSteps.coarseTarget(240, -1, 3))
        assertEquals(240, DurationSteps.coarseTarget(60, 1, 11))
        assertEquals(60, DurationSteps.coarseTarget(150, -1, 5))
        assertEquals(120, DurationSteps.coarseTarget(65, 1, 3))
    }

    @Test
    fun fastFlingLandsOnTheStopNearestItsProjection() {
        assertEquals(480, DurationSteps.fastTarget(60, 1, 6))
        assertEquals(1440, DurationSteps.fastTarget(60, 1, 20))
        assertEquals(240, DurationSteps.fastTarget(60, 1, 3))
        assertEquals(120, DurationSteps.fastTarget(480, -1, 6))
        assertNull(DurationSteps.fastTarget(1440, 1, 4))
        assertNull(DurationSteps.fastTarget(120, -1, 4))
    }

    @Test
    fun pathReachesItsTargetWithoutOvershoot() {
        val (values, _) = DurationSteps.path(95, 240, Tier.Fast)
        assertArrayEquals(intArrayOf(95, 120, 180, 240), values)
        val (down, tiers) = DurationSteps.path(60, 15, Tier.Coarse)
        assertArrayEquals(intArrayOf(60, 45, 30, 25, 20, 15), down)
        assertEquals(Tier.Fine, tiers.last())
    }

    @Test
    fun accessibleStepsGrowWithTheValue() {
        assertEquals(60, DurationSteps.accessibleStep(55, 1))
        assertEquals(75, DurationSteps.accessibleStep(60, 1))
        assertEquals(300, DurationSteps.accessibleStep(240, 1))
        assertEquals(55, DurationSteps.accessibleStep(60, -1))
        assertEquals(225, DurationSteps.accessibleStep(240, -1))
        assertEquals(240, DurationSteps.accessibleStep(300, -1))
        assertEquals(1440, DurationSteps.accessibleStep(1440, 1))
    }

    @Test
    fun setProgressRoundsToFive() {
        assertEquals(95, DurationSteps.nearest(93f))
        assertEquals(5, DurationSteps.nearest(0f))
    }

    @Test
    fun `a fling lands at most two stops beyond where the drag started`() {
        assertEquals(240, DurationSteps.reach(60, 1))
        assertEquals(1440, DurationSteps.reach(480, 1))
        assertEquals(1440, DurationSteps.reach(1000, 1))
        assertEquals(240, DurationSteps.reach(1440, -1))
        assertEquals(5, DurationSteps.reach(20, -1))
        assertEquals(240, DurationSteps.capped(1440, 60, 1))
        assertEquals(240, DurationSteps.capped(60, 1440, -1))
        assertEquals(480, DurationSteps.capped(480, 1440, -1))
        assertEquals(120, DurationSteps.capped(120, 60, 1))
        assertEquals(480, DurationSteps.stopAhead(300, 1))
        assertEquals(240, DurationSteps.stopAhead(300, -1))
        assertEquals(480, DurationSteps.stopAhead(480, 1))
        assertEquals(1440, DurationSteps.stopAhead(1320, 1))
        assertNull(DurationSteps.stopAhead(10, -1))
    }
}

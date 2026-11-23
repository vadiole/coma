package vadiole.brick

import org.junit.Assert.assertEquals
import org.junit.Test
import vadiole.brick.ui.common.DurationSteps

class DurationStepsTest {
    @Test
    fun accessibleStepsGrowWithTheValue() {
        assertEquals(60, DurationSteps.accessibleStep(55, 1))
        assertEquals(75, DurationSteps.accessibleStep(60, 1))
        assertEquals(300, DurationSteps.accessibleStep(240, 1))
        assertEquals(55, DurationSteps.accessibleStep(60, -1))
        assertEquals(225, DurationSteps.accessibleStep(240, -1))
        assertEquals(240, DurationSteps.accessibleStep(300, -1))
        assertEquals(1440, DurationSteps.accessibleStep(1440, 1))
        assertEquals(5, DurationSteps.accessibleStep(5, -1))
    }

    @Test
    fun nearestRoundsToFiveInsideTheRange() {
        assertEquals(95, DurationSteps.nearest(93f))
        assertEquals(5, DurationSteps.nearest(0f))
        assertEquals(1440, DurationSteps.nearest(2000f))
    }

    @Test
    fun aHarderFlickLandsOnARounderValue() {
        assertEquals(5, DurationSteps.flingStep(800f))
        assertEquals(15, DurationSteps.flingStep(2000f))
        assertEquals(60, DurationSteps.flingStep(4000f))
        assertEquals(85, DurationSteps.landing(87f, 5, 15f, 1))
        assertEquals(270, DurationSteps.landing(266f, 15, 15f, 1))
        assertEquals(660, DurationSteps.landing(683f, 60, 15f, 1))
        assertEquals(120, DurationSteps.landing(140f, 60, 480f, -1))
    }

    @Test
    fun aFlickMovesAtLeastOneStepItsOwnWayAndStaysInRange() {
        assertEquals(65, DurationSteps.landing(61f, 5, 60f, 1))
        assertEquals(55, DurationSteps.landing(59f, 5, 60f, -1))
        assertEquals(120, DurationSteps.landing(70f, 60, 65f, 1))
        assertEquals(1440, DurationSteps.landing(5000f, 60, 1400f, 1))
        assertEquals(5, DurationSteps.landing(-300f, 60, 100f, -1))
    }
}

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
}

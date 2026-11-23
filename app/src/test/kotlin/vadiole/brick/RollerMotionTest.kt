package vadiole.brick

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import vadiole.brick.ui.common.RollerMotion

class RollerMotionTest {
    @Test
    fun slowSpeedsKeepTheFineScale() {
        assertEquals(1f, RollerMotion.gain(0f), 0f)
        assertEquals(1f, RollerMotion.gain(RollerMotion.GAIN_FROM), 0f)
        assertEquals(5, RollerMotion.quantum(300f))
    }

    @Test
    fun gainAndTravelGrowWithSpeedWithoutACeilingOnTravel() {
        var lastGain = 0f
        var lastTravel = 0f
        for (speed in 0..8000 step 100) {
            val gain = RollerMotion.gain(speed.toFloat())
            val travel = RollerMotion.travel(speed.toFloat())
            assertTrue(gain >= lastGain)
            assertTrue(speed == 0 || travel > lastTravel)
            lastGain = gain
            lastTravel = travel
        }
        assertEquals(RollerMotion.GAIN_MAX, lastGain, 0f)
    }

    @Test
    fun aFlickGoesFurtherTheHarderItIs() {
        assertEquals(70, RollerMotion.target(15f, 600f))
        assertEquals(150, RollerMotion.target(15f, 1200f))
        assertEquals(360, RollerMotion.target(15f, 2000f))
        assertEquals(1440, RollerMotion.target(15f, 5000f))
        assertEquals(5, RollerMotion.target(480f, -2500f))
    }

    @Test
    fun aFlickLandsOnAValueAsRoundAsItWasFast() {
        assertEquals(0, RollerMotion.target(100f, 500f) % 5)
        assertEquals(0, RollerMotion.target(100f, 1000f) % 15)
        assertEquals(0, RollerMotion.target(100f, 2000f) % 60)
        assertEquals(0, RollerMotion.target(700f, -2000f) % 60)
    }

    @Test
    fun aFlickAlwaysMovesAtLeastOneStepItsOwnWay() {
        assertTrue(RollerMotion.target(60f, 250f) > 60)
        assertTrue(RollerMotion.target(60f, -250f) < 60)
        assertEquals(1440, RollerMotion.target(1440f, 3000f))
        assertEquals(5, RollerMotion.target(5f, -3000f))
    }

    @Test
    fun theShownValueNeverRunsBackDuringAFlick() {
        for (velocity in listOf(700f, 1500f, 3000f, -700f, -1500f, -3000f)) {
            val start = 95
            val fling = RollerMotion.Fling(start.toFloat(), velocity, 1f)
            var shown = start
            var steps = 0
            while (!fling.finished) {
                fling.advance(1f / 120f)
                val next = RollerMotion.shown(fling.value, RollerMotion.quantum(fling.speed), fling.direction, start)
                assertTrue("ran back at $velocity: $shown -> $next", (next - shown) * fling.direction >= 0)
                assertTrue((fling.target - next) * fling.direction >= 0)
                shown = next
                steps++
            }
            assertEquals(fling.target.toFloat(), fling.value, 0f)
            assertTrue(steps < 120 * 4)
        }
    }

    @Test
    fun aFlickLandsOnTheSameValueAtAnyFrameRate() {
        for (rate in listOf(30f, 60f, 90f, 120f)) {
            val fling = RollerMotion.Fling(15f, 1800f, 1f)
            while (!fling.finished) fling.advance(1f / rate)
            assertEquals(RollerMotion.target(15f, 1800f).toFloat(), fling.value, 0f)
        }
    }
}

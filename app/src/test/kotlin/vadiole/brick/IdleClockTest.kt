package vadiole.brick

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import vadiole.brick.widget.IdleClock
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.TimeZone

class IdleClockTest {
    private val minute = 60_000L
    private val hour = 60 * minute
    private val berlin = ZoneId.of("Europe/Berlin")
    private val kolkata = ZoneId.of("Asia/Kolkata")
    private val utc = ZoneId.of("UTC")

    private fun at(zone: ZoneId, text: String) = LocalDateTime.parse(text).atZone(zone).toInstant().toEpochMilli()

    private fun shown(now: Long, d: Long, zone: ZoneId): LocalDateTime {
        val id = IdleClock.zoneId(now, d, zone)
        val clockZone = TimeZone.getTimeZone(id).toZoneId()
        return ZonedDateTime.ofInstant(java.time.Instant.ofEpochMilli(now), clockZone).toLocalDateTime()
    }

    @Test
    fun `the clock shows the end of a lock started now`() {
        val now = at(berlin, "2026-11-23T20:05:00")
        assertEquals("GMT+02:35", IdleClock.zoneId(now, 95 * minute, berlin))
        assertEquals(LocalDateTime.parse("2026-11-23T21:40:00"), shown(now, 95 * minute, berlin))
    }

    @Test
    fun `a half hour zone keeps its minutes`() {
        val now = at(kolkata, "2026-11-23T10:00:00")
        assertEquals("GMT+06:00", IdleClock.zoneId(now, 30 * minute, kolkata))
        assertEquals(LocalDateTime.parse("2026-11-23T10:30:00"), shown(now, 30 * minute, kolkata))
    }

    @Test
    fun `offsets wrap into a single day`() {
        val now = at(utc, "2026-11-23T20:00:00")
        assertEquals("GMT-11:00", IdleClock.zoneId(now, 13 * hour, utc))
        assertEquals(LocalDateTime.parse("2026-11-23T09:00:00").toLocalTime(), shown(now, 13 * hour, utc).toLocalTime())
    }

    @Test
    fun `a whole day shows the current time`() {
        val now = at(berlin, "2026-11-23T20:05:00")
        assertEquals("GMT+01:00", IdleClock.zoneId(now, 24 * hour, berlin))
        assertTrue(IdleClock.isTomorrow(now, 24 * hour, berlin))
    }

    @Test
    fun `a dst change inside the lock is counted`() {
        val now = at(berlin, "2026-10-25T01:30:00")
        assertEquals(LocalDateTime.parse("2026-10-25T03:30:00").toLocalTime(), shown(now, 3 * hour, berlin).toLocalTime())
    }

    @Test
    fun `tomorrow is when the end falls on a later date`() {
        val now = at(berlin, "2026-11-23T22:30:00")
        assertFalse(IdleClock.isTomorrow(now, hour, berlin))
        assertTrue(IdleClock.isTomorrow(now, 2 * hour, berlin))
    }

    @Test
    fun `refresh comes when tomorrow starts to apply`() {
        val now = at(berlin, "2026-11-23T20:00:00")
        assertEquals(at(berlin, "2026-11-23T22:30:00"), IdleClock.nextRefresh(now, 90 * minute, berlin))
    }

    @Test
    fun `refresh comes at midnight once tomorrow already applies`() {
        val now = at(berlin, "2026-11-23T23:00:00")
        assertEquals(at(berlin, "2026-11-24T00:00:00"), IdleClock.nextRefresh(now, 2 * hour, berlin))
    }

    @Test
    fun `refresh comes a lock before a dst change`() {
        val now = at(berlin, "2026-10-25T00:10:00")
        assertEquals(at(utc, "2026-10-24T23:30:00"), IdleClock.nextRefresh(now, 90 * minute, berlin))
    }
}

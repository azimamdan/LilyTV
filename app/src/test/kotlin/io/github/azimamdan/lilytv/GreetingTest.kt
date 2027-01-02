package io.github.azimamdan.lilytv

import java.time.Instant
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GreetingTest {
    @Test
    fun `the greeting follows the time of the day`() {
        fun at(hour: Int, minute: Int) = greetingAt(LocalTime.of(hour, minute))
        assertEquals(R.string.good_evening, at(4, 59))
        assertEquals(R.string.good_morning, at(5, 0))
        assertEquals(R.string.good_morning, at(11, 59))
        assertEquals(R.string.good_afternoon, at(12, 0))
        assertEquals(R.string.good_afternoon, at(18, 59))
        assertEquals(R.string.good_evening, at(19, 0))
    }

    @Test
    fun `a time before the build is wrong`() {
        val built = Instant.parse("2027-01-02T10:00:00Z")
        val zone = ZoneId.of("Asia/Kuala_Lumpur")
        assertNull(clockOf(Instant.parse("2023-01-01T00:00:00Z"), built, zone))
        assertEquals(LocalDateTime.of(2027, 1, 2, 18, 0), clockOf(built, built, zone))
    }
}

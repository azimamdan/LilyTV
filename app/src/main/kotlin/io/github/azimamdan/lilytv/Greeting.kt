package io.github.azimamdan.lilytv

import androidx.annotation.StringRes
import java.time.Instant
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

/** Null if the TV has a time before LilyTV was built, which is wrong for certain. */
fun clockOf(now: Instant, built: Instant, zone: ZoneId): LocalDateTime? =
    if (now < built) null else LocalDateTime.ofInstant(now, zone)

@StringRes
fun greetingAt(time: LocalTime): Int = when (time.hour) {
    in 5..11 -> R.string.good_morning
    in 12..18 -> R.string.good_afternoon
    else -> R.string.good_evening
}

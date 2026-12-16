package io.github.benjaminbiber.quitt.standing

import java.time.Clock
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

/** Uhr, die ein Test vorstellen kann, etwa über Mitternacht. */
class MutableClock(var now: LocalDateTime, private val zone: ZoneId = ZoneId.of("Europe/Berlin")) : Clock() {
    override fun getZone(): ZoneId = zone

    override fun withZone(zone: ZoneId): Clock = MutableClock(now, zone)

    override fun instant(): Instant = now.atZone(zone).toInstant()
}

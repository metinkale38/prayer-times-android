/*
PrayTimes-Java: Prayer Times Java Calculator (ver 0.9)

Copyright (C) 2007-2011 PrayTimes.org (JS Code ver 2.3)
Copyright (C) 2017 Metin Kale (Java Code)

Developer JS: Hamid Zarrabi-Zadeh
Developer Java: Metin Kale

License: GNU LGPL v3.0

TERMS OF USE:
	Permission is granted to use this code, with or
	without modification, in any website or application
	provided that credit is given to the original work
	with a link back to PrayTimes.org.

This program is distributed in the hope that it will
be useful, but WITHOUT ANY WARRANTY.

PLEASE DO NOT REMOVE THIS COPYRIGHT BLOCK.

*/
package com.metinkale.prayer.times

import dev.metinkale.calctimes.HighLatsAdjustment
import dev.metinkale.calctimes.Midnight
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

/**
 * Maps enum names stored by older app versions ("Standard"/"Jafari") to the
 * current Midnight enum, tolerating unknown values as well.
 */
object LegacyMidnightSerializer : KSerializer<Midnight> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("LegacyMidnight", PrimitiveKind.STRING)

    override fun serialize(encoder: Encoder, value: Midnight) =
        encoder.encodeString(value.name)

    override fun deserialize(decoder: Decoder): Midnight = when (decoder.decodeString()) {
        "Standard", "SunsetSunrise" -> Midnight.SunsetSunrise
        "Jafari", "SunsetFajr" -> Midnight.SunsetFajr
        else -> Midnight.SunsetSunrise
    }
}

@Serializable
data class LegacyPrayTimes(
    val lat: Double = 0.0,
    val lng: Double = 0.0,
    val elv: Double = 0.0,
    val highLats: HighLatsAdjustment = HighLatsAdjustment.None,
    @Serializable(with = LegacyMidnightSerializer::class)
    val midnight: Midnight = Midnight.SunsetSunrise,
    val timeZone: String = "UTC",
    val minutes: List<Int> = List(LegacyTimes.entries.size) { 0 },
    val angles: List<Double> = List(LegacyTimes.entries.size) { 0.0 },
)

enum class LegacyTimes {
    Imsak,
    Fajr,
    Sunrise,
    Zawal,
    Dhuhr,
    AsrShafi,
    AsrHanafi,
    Sunset,
    Maghrib,
    Ishaa,
    Midnight
}
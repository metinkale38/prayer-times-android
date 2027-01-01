package com.metinkale.prayer.times.calc

import dev.metinkale.calctimes.CalcTimes
import dev.metinkale.openprayertimes.CalcTimesSerializer as UpstreamCalcTimesSerializer

object CalcTimesCompat {
    fun serializeCalcTimes(value: CalcTimes): String =
        UpstreamCalcTimesSerializer.serializeCalcTimes(value)

    fun deserializeCalcTimes(key: String): CalcTimes =
        UpstreamCalcTimesSerializer.deserializeCalcTimes(normalizeLegacyKey(key))

    internal fun normalizeLegacyKey(key: String): String {
        val parts = key.split(";")
        // Short method names use only five fields; custom methods start at index 4.
        if (parts.size <= 5) return key
        val midnight = when (parts[5]) {
            "Standard", "SunsetSunrise" -> "SunsetSunrise"
            "Jafari", "SunsetFajr" -> "SunsetFajr"
            else -> "SunsetSunrise"
        }
        if (midnight == parts[5]) return key
        return parts.toMutableList().also { it[5] = midnight }.joinToString(";")
    }
}

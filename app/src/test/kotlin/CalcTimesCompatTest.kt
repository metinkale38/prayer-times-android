import com.metinkale.prayer.times.calc.CalcTimesCompat
import dev.metinkale.calctimes.Midnight
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class CalcTimesCompatTest {
    private fun legacyKey(midnight: String) =
        "52.52;13.4;;Europe::Berlin;None;$midnight;;0;18;0;0;0;0;0;0;;0;17;0;Max;true"

    @Test
    fun `maps legacy Standard midnight to SunsetSunrise`() {
        val times = CalcTimesCompat.deserializeCalcTimes(legacyKey("Standard"))
        assertEquals(Midnight.SunsetSunrise, times.method.midnight)
    }

    @Test
    fun `maps legacy Jafari midnight to SunsetFajr`() {
        val times = CalcTimesCompat.deserializeCalcTimes(legacyKey("Jafari"))
        assertEquals(Midnight.SunsetFajr, times.method.midnight)
    }

    @Test
    fun `falls back for unknown midnight values`() {
        val times = CalcTimesCompat.deserializeCalcTimes(legacyKey("Unknown"))
        assertEquals(Midnight.SunsetSunrise, times.method.midnight)
    }

    @Test
    fun `leaves serialized short method names unchanged`() {
        val key = "52.52;13.4;;Europe::Berlin;MWL"
        assertEquals(key, CalcTimesCompat.normalizeLegacyKey(key))
    }
}

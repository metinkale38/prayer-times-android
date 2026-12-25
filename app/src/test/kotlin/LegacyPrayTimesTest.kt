import com.metinkale.prayer.times.LegacyPrayTimes
import dev.metinkale.calctimes.Midnight
import kotlinx.serialization.json.Json
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class LegacyPrayTimesTest {
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun `decodes legacy Standard and Jafari midnight enum values`() {
        val standard = json.decodeFromString(
            LegacyPrayTimes.serializer(),
            """{"highLats":"None","midnight":"Standard"}"""
        )
        val jafari = json.decodeFromString(
            LegacyPrayTimes.serializer(),
            """{"highLats":"None","midnight":"Jafari"}"""
        )
        assertEquals(Midnight.SunsetSunrise, standard.midnight)
        assertEquals(Midnight.SunsetFajr, jafari.midnight)
    }

    @Test
    fun `falls back to default for unknown midnight value`() {
        val decoded = json.decodeFromString(
            LegacyPrayTimes.serializer(),
            """{"highLats":"None","midnight":"Unknown"}"""
        )
        assertEquals(Midnight.SunsetSunrise, decoded.midnight)
    }
}

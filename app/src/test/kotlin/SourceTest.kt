import com.metinkale.prayer.times.times.Source
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class SourceTest {
    @Test
    fun `known provider names map to their display names`() {
        assertEquals("Diyanet", Source.fromName("Diyanet")?.fullName)
        assertEquals("NamazVakti.com", Source.fromName("NVC")?.fullName)
    }

    @Test
    fun `unknown provider names are filtered`() {
        assertNull(Source.fromName("FutureProvider"))
    }
}

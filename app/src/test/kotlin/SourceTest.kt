import com.metinkale.prayer.times.times.Source
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class SourceTest {
    @Test
    fun `known provider names map to their display names`() {
        assertEquals("Diyanet", Source.valueOf("Diyanet").fullName)
        assertEquals("NamazVakti.com", Source.valueOf("NVC").fullName)
    }
}

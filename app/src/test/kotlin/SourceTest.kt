import com.metinkale.prayer.times.times.Source
import com.metinkale.prayer.times.times.SourceSerializer
import kotlinx.serialization.json.Json
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class SourceTest {
    @Test
    fun `known providers keep their metadata`() {
        assertEquals("Vaktija.eu", Source.fromName("VaktijaEu").fullName)
        assertEquals("Vaktija.ba", Source.fromName("VaktijaBa").fullName)
        assertEquals("JAKIM e-Solat", Source.fromName("JAKIM").fullName)
    }

    @Test
    fun `unknown provider names round trip`() {
        val unknown = Source.fromName("FutureProvider")

        assertEquals("FutureProvider", unknown.name)
        assertEquals("FutureProvider", unknown.fullName)

        val encoded = Json.encodeToString(SourceSerializer, unknown)
        assertEquals("\"FutureProvider\"", encoded)
        assertEquals(unknown, Json.decodeFromString(SourceSerializer, encoded))
    }

    @Test
    fun `legacy source names decode to known sources`() {
        assertEquals(
            Source.Diyanet,
            Json.decodeFromString(SourceSerializer, "\"Diyanet\"")
        )
    }
}

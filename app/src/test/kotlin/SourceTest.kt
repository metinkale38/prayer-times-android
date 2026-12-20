import com.metinkale.prayer.times.times.Source
import com.metinkale.prayer.times.times.SourceSerializer
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class SourceTest {
    @Test
    fun `known providers keep their metadata`() {
        assertEquals("Vaktija.eu", Source.fromName("VaktijaEu")?.fullName)
        assertEquals("Vaktija.ba", Source.fromName("VaktijaBa")?.fullName)
        assertEquals("JAKIM e-Solat", Source.fromName("JAKIM")?.fullName)
    }

    @Test
    fun `unknown provider names are not resolved`() {
        assertNull(Source.fromName("FutureProvider"))
        assertNull(Source.fromName("VaktijaEu "))
    }

    @Test
    fun `unknown stored provider names are rejected`() {
        val result = runCatching {
            Json.decodeFromString(SourceSerializer, "\"FutureProvider\"")
        }

        assertEquals(SerializationException::class.java, result.exceptionOrNull()?.javaClass)
    }

    @Test
    fun `legacy source names decode to known sources`() {
        assertEquals(
            Source.Diyanet,
            Json.decodeFromString(SourceSerializer, "\"Diyanet\"")
        )
    }

    @Test
    fun `known source names round trip`() {
        val source = Source.fromName("VaktijaEu")
        assertNotNull(source)

        val encoded = Json.encodeToString(SourceSerializer, source!!)
        assertEquals("\"VaktijaEu\"", encoded)
        assertEquals(source, Json.decodeFromString(SourceSerializer, encoded))
    }
}

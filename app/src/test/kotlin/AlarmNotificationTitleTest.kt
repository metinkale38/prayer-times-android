import com.metinkale.prayer.times.alarm.notificationTitleOffset
import com.metinkale.prayer.times.times.Vakit
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.time.LocalDateTime

class AlarmNotificationTitleTest {
    private val day = LocalDate.of(2027, 1, 1)
    private val vakitTimes = listOf(
        LocalDateTime.of(day, java.time.LocalTime.of(5, 0)),
        LocalDateTime.of(day, java.time.LocalTime.of(6, 0)),
        LocalDateTime.of(day, java.time.LocalTime.of(12, 0)),
        LocalDateTime.of(day, java.time.LocalTime.of(15, 0)),
        LocalDateTime.of(day, java.time.LocalTime.of(18, 0)),
        LocalDateTime.of(day, java.time.LocalTime.of(20, 0))
    )

    private fun at(hour: Int, minute: Int) =
        LocalDateTime.of(day, java.time.LocalTime.of(hour, minute))

    private fun offsetFor(
        times: Set<Vakit>,
        currentTime: Int,
        at: LocalDateTime
    ) = notificationTitleOffset(
        times = times,
        currentTime = currentTime,
        timeAt = { vakitTimes[Vakit.getByIndex(it).ordinal] },
        at = at
    )

    @Test
    fun `scheduled sunrise alarm is reported as on time even when delivered late`() {
        val (minutes, vakit) = offsetFor(setOf(Vakit.SUN), Vakit.SUN.ordinal, at(6, 0))

        minutes shouldBe 0
        vakit shouldBe Vakit.SUN
    }

    @Test
    fun `configured offset before sunrise is preserved`() {
        val (minutes, vakit) = offsetFor(setOf(Vakit.SUN), Vakit.SUN.ordinal, at(5, 55))

        minutes shouldBe -5
        vakit shouldBe Vakit.SUN
    }

    @Test
    fun `configured offset after prayer is preserved`() {
        val (minutes, vakit) = offsetFor(setOf(Vakit.FAJR), Vakit.FAJR.ordinal, at(5, 10))

        minutes shouldBe 10
        vakit shouldBe Vakit.FAJR
    }

    @Test
    fun `selects closer next configured prayer`() {
        val times = setOf(Vakit.FAJR, Vakit.SUN)
        val (minutes, vakit) = offsetFor(times, Vakit.FAJR.ordinal, at(5, 55))

        minutes shouldBe -5
        vakit shouldBe Vakit.SUN
    }
}

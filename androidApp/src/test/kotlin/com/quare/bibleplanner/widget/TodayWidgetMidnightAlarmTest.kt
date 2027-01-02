package com.quare.bibleplanner.widget

import android.app.AlarmManager
import android.app.Application
import android.content.Intent
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowAlarmManager
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.TimeZone
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
@Config(
    sdk = [35],
    application = Application::class,
)
internal class TodayWidgetMidnightAlarmTest {
    private val defaultTimeZone = TimeZone.getDefault()
    private lateinit var context: Application
    private lateinit var alarmManager: ShadowAlarmManager
    private lateinit var midnightAlarm: TodayWidgetMidnightAlarm

    @AfterTest
    fun tearDown() {
        TimeZone.setDefault(defaultTimeZone)
    }

    @Test
    fun `GIVEN a phone in Sao Paulo WHEN setting the alarm THEN it is for the next midnight there`() {
        // Given
        prepareScenario(zoneId = "America/Sao_Paulo")
        val dateBefore = LocalDate.now()

        // When
        midnightAlarm.set()

        // Then
        assertNextMidnight(
            dateBefore = dateBefore,
            zoneId = "America/Sao_Paulo",
        )
    }

    // Half a day away from the other zone, so a midnight of a fixed zone fails one of the two.
    @Test
    fun `GIVEN a phone in Tokyo WHEN setting the alarm THEN it is for the next midnight there`() {
        // Given
        prepareScenario(zoneId = "Asia/Tokyo")
        val dateBefore = LocalDate.now()

        // When
        midnightAlarm.set()

        // Then
        assertNextMidnight(
            dateBefore = dateBefore,
            zoneId = "Asia/Tokyo",
        )
    }

    @Test
    fun `GIVEN no alarm WHEN setting it THEN it does not wake the phone`() {
        // Given
        prepareScenario()

        // When
        midnightAlarm.set()

        // Then
        assertEquals(
            expected = AlarmManager.RTC,
            actual = getSingleAlarm().getType(),
        )
    }

    @Test
    fun `GIVEN no alarm WHEN setting it THEN it reaches the receiver that draws the new date`() {
        // Given
        prepareScenario()

        // When
        midnightAlarm.set()

        // Then
        val intent = getAlarmIntent()
        assertEquals(
            expected = TodayWidgetDateReceiver::class.java.name,
            actual = intent.component?.className,
        )
        assertEquals(
            expected = TodayWidgetDateReceiver.ACTION_MIDNIGHT,
            actual = intent.action,
        )
    }

    @Test
    fun `GIVEN an alarm already set WHEN setting it again THEN there is still one`() {
        // Given
        prepareScenario()
        midnightAlarm.set()

        // When
        midnightAlarm.set()

        // Then
        assertEquals(
            expected = 1,
            actual = alarmManager.scheduledAlarms.size,
        )
    }

    @Test
    fun `GIVEN an alarm set WHEN canceling it THEN none is left`() {
        // Given
        prepareScenario()
        midnightAlarm.set()

        // When
        midnightAlarm.cancel()

        // Then
        assertTrue(alarmManager.scheduledAlarms.isEmpty())
    }

    // The date is read again after the alarm is set, in case the test itself runs over midnight.
    private fun assertNextMidnight(
        dateBefore: LocalDate,
        zoneId: String,
    ) {
        val triggerTime = ZonedDateTime.ofInstant(
            Instant.ofEpochMilli(getSingleAlarm().triggerAtMs),
            ZoneId.of(zoneId),
        )
        assertEquals(
            expected = LocalTime.MIDNIGHT,
            actual = triggerTime.toLocalTime(),
        )
        assertContains(
            iterable = setOf(dateBefore, LocalDate.now()).map { date -> date.plusDays(1) },
            element = triggerTime.toLocalDate(),
        )
    }

    private fun getSingleAlarm(): ShadowAlarmManager.ScheduledAlarm = alarmManager.scheduledAlarms.single()

    // Robolectric has no other way to the PendingIntent of an alarm.
    @Suppress("DEPRECATION")
    private fun getAlarmIntent(): Intent = shadowOf(getSingleAlarm().operation).savedIntent

    private fun prepareScenario(zoneId: String = "America/Sao_Paulo") {
        TimeZone.setDefault(TimeZone.getTimeZone(zoneId))
        context = RuntimeEnvironment.getApplication()
        alarmManager = shadowOf(context.getSystemService(AlarmManager::class.java))
        midnightAlarm = TodayWidgetMidnightAlarm(context)
    }
}

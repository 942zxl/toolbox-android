package com.toolbox.app.tools.alarm

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class AlarmLogicTest {
    private val zone = ZoneId.of("UTC")

    private fun ms(year: Int, month: Int, day: Int, hour: Int, minute: Int): Long =
        LocalDateTime.of(year, month, day, hour, minute).atZone(zone).toInstant().toEpochMilli()

    // 2026-12-20 is a Sunday, 2026-12-21 is a Monday.

    @Test
    fun oneTimeAlarmTodayWhenLater() {
        val alarm = Alarm(id = 1, hour = 9, minute = 0)
        val now = ms(2026, 12, 20, 8, 0)
        assertEquals(ms(2026, 12, 20, 9, 0), nextTriggerAt(alarm, now, zone))
    }

    @Test
    fun oneTimeAlarmTomorrowWhenPassed() {
        val alarm = Alarm(id = 1, hour = 9, minute = 0)
        val now = ms(2026, 12, 20, 10, 0)
        assertEquals(ms(2026, 12, 21, 9, 0), nextTriggerAt(alarm, now, zone))
    }

    @Test
    fun oneTimeAlarmExactlyNowMovesToTomorrow() {
        val alarm = Alarm(id = 1, hour = 9, minute = 0)
        val now = ms(2026, 12, 20, 9, 0)
        assertEquals(ms(2026, 12, 21, 9, 0), nextTriggerAt(alarm, now, zone))
    }

    @Test
    fun disabledAlarmReturnsNull() {
        val alarm = Alarm(id = 1, hour = 9, minute = 0, enabled = false)
        assertNull(nextTriggerAt(alarm, ms(2026, 12, 20, 8, 0), zone))
    }

    @Test
    fun repeatingAlarmFindsSelectedWeekday() {
        val alarm = Alarm(id = 1, hour = 9, minute = 0, repeatDays = dayBit(DayOfWeek.MONDAY))
        val now = ms(2026, 12, 20, 10, 0)
        assertEquals(ms(2026, 12, 21, 9, 0), nextTriggerAt(alarm, now, zone))
    }

    @Test
    fun repeatingAlarmWrapsToNextWeek() {
        val alarm = Alarm(id = 1, hour = 9, minute = 0, repeatDays = dayBit(DayOfWeek.MONDAY))
        val now = ms(2026, 12, 21, 10, 0)
        assertEquals(ms(2026, 12, 28, 9, 0), nextTriggerAt(alarm, now, zone))
    }

    @Test
    fun repeatingAlarmEveryDayPicksTomorrowAfterTodayPassed() {
        val alarm = Alarm(id = 1, hour = 9, minute = 0, repeatDays = EVERY_DAY_MASK)
        val now = ms(2026, 12, 21, 10, 0)
        assertEquals(ms(2026, 12, 22, 9, 0), nextTriggerAt(alarm, now, zone))
    }

    @Test
    fun skipNextSkipsNearestOccurrence() {
        val alarm = Alarm(
            id = 1,
            hour = 9,
            minute = 0,
            repeatDays = dayBit(DayOfWeek.MONDAY),
            skipNext = true,
        )
        val now = ms(2026, 12, 20, 10, 0)
        assertEquals(ms(2026, 12, 28, 9, 0), nextTriggerAt(alarm, now, zone))
    }

    @Test
    fun skipNextOnOneTimeAlarmSkipsEntirely() {
        val alarm = Alarm(id = 1, hour = 9, minute = 0, skipNext = true)
        assertNull(nextTriggerAt(alarm, ms(2026, 12, 20, 8, 0), zone))
    }

    @Test
    fun datedAlarmReturnsFutureDate() {
        val date = LocalDate.of(2026, 12, 25).toEpochDay()
        val alarm = Alarm(id = 1, hour = 7, minute = 30, dateEpochDay = date)
        val now = ms(2026, 12, 20, 8, 0)
        assertEquals(ms(2026, 12, 25, 7, 30), nextTriggerAt(alarm, now, zone))
    }

    @Test
    fun datedAlarmReturnsNullWhenDatePassed() {
        val date = LocalDate.of(2026, 12, 19).toEpochDay()
        val alarm = Alarm(id = 1, hour = 7, minute = 30, dateEpochDay = date)
        assertNull(nextTriggerAt(alarm, ms(2026, 12, 20, 8, 0), zone))
    }

    @Test
    fun datedAlarmIsOneTimeEvenIfRepeatDaysSet() {
        val date = LocalDate.of(2026, 12, 25).toEpochDay()
        val alarm = Alarm(id = 1, hour = 7, minute = 30, repeatDays = EVERY_DAY_MASK, dateEpochDay = date)
        assertTrue(alarm.isDated)
        assertFalse(alarm.isRepeating)
        assertTrue(alarm.isOneTime)
    }

    @Test
    fun addAlarmAssignsIncrementingIdsAndClampsFields() {
        val first = addAlarm(emptyList(), hour = 25, minute = 60, label = "  起床 ", repeatDays = 999)
        assertEquals(1L, first.single().id)
        assertEquals(23, first.single().hour)
        assertEquals(59, first.single().minute)
        assertEquals("起床", first.single().label)
        assertEquals(EVERY_DAY_MASK, first.single().repeatDays)

        val second = addAlarm(first, hour = 6, minute = 5, label = "", dateEpochDay = 10L)
        assertEquals(2L, second.last().id)
        assertEquals(0, second.last().repeatDays)
    }

    @Test
    fun updateAlarmReplacesAndClearsSkipNext() {
        val alarms = listOf(
            Alarm(id = 1, hour = 6, minute = 0, label = "old"),
            Alarm(id = 2, hour = 7, minute = 0, repeatDays = EVERY_DAY_MASK, skipNext = true),
        )
        val updated = updateAlarm(alarms, alarms[1].copy(skipNext = true, hour = 8, label = " new "))
        assertEquals(8, updated[1].hour)
        assertEquals("new", updated[1].label)
        assertFalse(updated[1].skipNext)
        assertEquals(alarms[0], updated[0])
    }

    @Test
    fun deleteAlarmRemovesById() {
        val alarms = listOf(Alarm(id = 1, hour = 6, minute = 0), Alarm(id = 2, hour = 7, minute = 0))
        assertEquals(listOf(2L), deleteAlarm(alarms, 1L).map { it.id })
    }

    @Test
    fun toggleAlarmFlipsEnabledAndClearsSkipNext() {
        val alarms = listOf(Alarm(id = 1, hour = 6, minute = 0, repeatDays = 1, skipNext = true))
        val off = toggleAlarm(alarms, 1L).single()
        assertFalse(off.enabled)
        assertFalse(off.skipNext)
        val on = toggleAlarm(listOf(off), 1L).single()
        assertTrue(on.enabled)
    }

    @Test
    fun skipNextOnlyAppliesToEnabledRepeatingAlarms() {
        val repeating = Alarm(id = 1, hour = 6, minute = 0, repeatDays = 1)
        val oneTime = Alarm(id = 2, hour = 6, minute = 0)
        val disabled = Alarm(id = 3, hour = 6, minute = 0, repeatDays = 1, enabled = false)
        val input = listOf(repeating, oneTime, disabled)
        assertTrue(skipNextAlarm(input, 1L)[0].skipNext)
        assertFalse(skipNextAlarm(input, 2L)[1].skipNext)
        assertFalse(skipNextAlarm(input, 3L)[2].skipNext)
    }

    @Test
    fun dismissAlarmDisablesOneTimeAndKeepsRepeating() {
        val alarms = listOf(
            Alarm(id = 1, hour = 6, minute = 0),
            Alarm(id = 2, hour = 7, minute = 0, repeatDays = EVERY_DAY_MASK, skipNext = true),
        )
        val afterOneTime = dismissAlarm(alarms, 1L)[0]
        assertFalse(afterOneTime.enabled)
        val afterRepeating = dismissAlarm(alarms, 2L)[1]
        assertTrue(afterRepeating.enabled)
        assertFalse(afterRepeating.skipNext)
    }

    @Test
    fun snoozeAddsTenMinutes() {
        assertEquals(600_000L, snoozeTriggerAt(1_000L) - 1_000L)
    }

    @Test
    fun snoozeAlarmTriggersBeforeNextRegularOccurrence() {
        val alarm = Alarm(id = 1, hour = 9, minute = 0, repeatDays = EVERY_DAY_MASK)
        val now = ms(2026, 12, 20, 9, 0) + 30_000
        val snoozed = snoozeAlarm(listOf(alarm), 1L, now).single()
        assertEquals(now + SNOOZE_MS, snoozed.snoozeUntilMs)
        assertEquals(now + SNOOZE_MS, nextTriggerAt(snoozed, now, zone))
        assertEquals(ms(2026, 12, 21, 9, 0), nextTriggerAt(snoozed, now + SNOOZE_MS + 1, zone))
    }

    @Test
    fun snoozeAlarmIgnoresDisabledAlarm() {
        val alarm = Alarm(id = 1, hour = 9, minute = 0, enabled = false)
        assertNull(snoozeAlarm(listOf(alarm), 1L, 1_000L).single().snoozeUntilMs)
    }

    @Test
    fun dismissAlarmClearsSnooze() {
        val snoozed = listOf(Alarm(id = 1, hour = 9, minute = 0, snoozeUntilMs = 5_000L))
        assertNull(dismissAlarm(snoozed, 1L).single().snoozeUntilMs)
        assertFalse(dismissAlarm(snoozed, 1L).single().enabled)
    }

    @Test
    fun toggleAndUpdateClearSnooze() {
        val snoozed = listOf(Alarm(id = 1, hour = 9, minute = 0, snoozeUntilMs = 5_000L))
        assertNull(toggleAlarm(snoozed, 1L).single().snoozeUntilMs)
        assertNull(updateAlarm(snoozed, snoozed[0].copy(hour = 10)).single().snoozeUntilMs)
    }

    @Test
    fun formatTimeZeroPads() {
        assertEquals("07:05", formatTime(7, 5))
        assertEquals("23:59", formatTime(23, 59))
    }

    @Test
    fun formatDateUsesIsoDate() {
        assertEquals("2026-12-25", formatDate(LocalDate.of(2026, 12, 25).toEpochDay()))
    }

    @Test
    fun encodeDecodeRoundTrip() {
        val alarms = listOf(
            Alarm(id = 1, hour = 6, minute = 30, label = "起床", repeatDays = EVERY_DAY_MASK, skipNext = true),
            Alarm(id = 2, hour = 7, minute = 0, label = "纪念日", dateEpochDay = 20_000L, soundUri = "content://x"),
        )
        assertEquals(alarms, decodeAlarms(encodeAlarms(alarms)))
    }

    @Test
    fun decodeInvalidReturnsEmpty() {
        assertTrue(decodeAlarms(null).isEmpty())
        assertTrue(decodeAlarms("").isEmpty())
        assertTrue(decodeAlarms("not json").isEmpty())
    }

    @Test
    fun dayBitMatchesDayOfWeek() {
        assertEquals(1, dayBit(DayOfWeek.MONDAY))
        assertEquals(64, dayBit(DayOfWeek.SUNDAY))
        assertTrue(isDaySelected(1, DayOfWeek.MONDAY))
        assertFalse(isDaySelected(1, DayOfWeek.TUESDAY))
    }
}

package com.example.adhdlauncher.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class GlanceEngineTest {

    private fun app(pkg: String, label: String, category: AppCategory = AppCategory.TOOLS) = AppInfo(
        packageName = pkg,
        activityName = "$pkg.MainActivity",
        label = label,
        iconBitmap = null,
        category = category
    )

    private fun millisAt(hour: Int, minute: Int): Long {
        return Calendar.getInstance().apply {
            set(Calendar.YEAR, 2026)
            set(Calendar.MONTH, Calendar.MAY)
            set(Calendar.DAY_OF_MONTH, 15)
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    @Test
    fun testSelectHeadline_priorityQueue() {
        val now = millisAt(14, 0)
        // 1. Low battery (<=15%, not charging) overrides overuse and event
        val lowBatt = GlanceEngine.selectHeadline(
            GlanceInputs(
                nowMillis = now,
                batteryPercent = 12,
                isCharging = false,
                overuseTopAppLabel = "YouTube",
                overuseMinutesToday = 60,
                calendarEnabled = true,
                nextEventTitle = "MTG",
                nextEventStartMillis = now + 20 * 60_000L
            )
        )
        assertEquals(GlanceHeadlineKind.LOW_BATTERY, lowBatt.kind)
        assertTrue(lowBatt.isWarning)

        // Charging ignores low battery and falls to overuse
        val charging = GlanceEngine.selectHeadline(
            GlanceInputs(
                nowMillis = now,
                batteryPercent = 12,
                isCharging = true,
                overuseTopAppLabel = "YouTube",
                overuseMinutesToday = 60,
                calendarEnabled = true,
                nextEventTitle = "MTG",
                nextEventStartMillis = now + 20 * 60_000L
            )
        )
        assertEquals(GlanceHeadlineKind.OVERUSE, charging.kind)
        assertTrue(charging.isWarning)

        // Overuse disabled falls to event
        val eventHeadline = GlanceEngine.selectHeadline(
            GlanceInputs(
                nowMillis = now,
                batteryPercent = 70,
                overuseEnabled = false,
                overuseTopAppLabel = "YouTube",
                overuseMinutesToday = 60,
                calendarEnabled = true,
                nextEventTitle = "MTG",
                nextEventStartMillis = now + 20 * 60_000L
            )
        )
        assertEquals(GlanceHeadlineKind.EVENT, eventHeadline.kind)
        assertTrue(eventHeadline.text.contains("MTG"))
    }

    @Test
    fun testSelectHeadline_nightAndAlarmCountdowns() {
        val nightBefore = millisAt(22, 40) // 20 min before 23:00
        val nightHeadline = GlanceEngine.selectHeadline(
            GlanceInputs(
                nowMillis = nightBefore,
                batteryPercent = 80,
                countdownThresholdMinutes = 30
            )
        )
        assertEquals(GlanceHeadlineKind.NIGHT_COUNTDOWN, nightHeadline.kind)
        assertTrue(nightHeadline.text.contains("20分"))

        val afterTarget = millisAt(23, 10)
        val alarmSoon = afterTarget + 15 * 60_000L
        val alarmHeadline = GlanceEngine.selectHeadline(
            GlanceInputs(
                nowMillis = afterTarget,
                batteryPercent = 80,
                nextAlarmTriggerMillis = alarmSoon,
                countdownThresholdMinutes = 30
            )
        )
        assertEquals(GlanceHeadlineKind.ALARM_COUNTDOWN, alarmHeadline.kind)
        assertTrue(alarmHeadline.text.contains("15分"))

        val normalHeadline = GlanceEngine.selectHeadline(
            GlanceInputs(
                nowMillis = millisAt(10, 0),
                batteryPercent = 65,
                isCharging = true
            )
        )
        assertEquals(GlanceHeadlineKind.NORMAL, normalHeadline.kind)
        assertFalse(normalHeadline.isWarning)
        assertTrue(normalHeadline.text.contains("65%"))
    }

    @Test
    fun testSelectChip_priorityTransitionAwayAudioLearned() {
        val now = millisAt(10, 0)
        val transitionApp = app("com.example.trn", "Todo", AppCategory.TOOLS)
        val financeApp = app("com.example.fin", "Pay", AppCategory.FINANCE)
        val mediaApp = app("com.example.med", "Music", AppCategory.MEDIA)
        val learnedApp = app("com.example.lrn", "Notes", AppCategory.TOOLS)

        val candidates = GlanceAppCandidates(
            transitionApp = transitionApp,
            financeTopApp = financeApp,
            mediaTopApp = mediaApp,
            learnedTopApp = learnedApp
        )

        val c1 = GlanceEngine.selectChip(
            GlanceInputs(nowMillis = now, isAwayFromHome = true, isAudioOutputConnected = true),
            candidates
        )
        assertEquals(GlanceChipReason.TRANSITION, c1?.reason)

        val c2 = GlanceEngine.selectChip(
            GlanceInputs(
                nowMillis = now,
                transitionEnabled = false,
                isAwayFromHome = true,
                isAudioOutputConnected = true
            ),
            candidates
        )
        assertEquals(GlanceChipReason.AWAY, c2?.reason)

        val c3 = GlanceEngine.selectChip(
            GlanceInputs(
                nowMillis = now,
                transitionEnabled = false,
                isAwayFromHome = false,
                isAudioOutputConnected = true
            ),
            candidates
        )
        assertEquals(GlanceChipReason.AUDIO, c3?.reason)

        val c4 = GlanceEngine.selectChip(
            GlanceInputs(
                nowMillis = now,
                transitionEnabled = false,
                envTriggersEnabled = false,
                isAwayFromHome = true,
                isAudioOutputConnected = true
            ),
            candidates
        )
        assertEquals(GlanceChipReason.LEARNED, c4?.reason)

        val cNull = GlanceEngine.selectChip(
            GlanceInputs(nowMillis = now),
            GlanceAppCandidates()
        )
        assertNull(cNull)
    }

    @Test
    fun testComputeForegroundMinutesByPackage_aggregatesExactTodaySessions() {
        val startOfDay = millisAt(0, 0)
        val now = millisAt(12, 0)

        val events = listOf(
            // Orphan pause before any resume today should be ignored
            UsageEventSample("com.example.video", isForegroundStart = false, timestampMillis = startOfDay + 5 * 60_000L),
            // Session 1: 10 min
            UsageEventSample("com.example.video", isForegroundStart = true, timestampMillis = startOfDay + 60 * 60_000L),
            UsageEventSample("com.example.video", isForegroundStart = false, timestampMillis = startOfDay + 70 * 60_000L),
            // Session 2: 25 min
            UsageEventSample("com.example.video", isForegroundStart = true, timestampMillis = startOfDay + 120 * 60_000L),
            UsageEventSample("com.example.video", isForegroundStart = false, timestampMillis = startOfDay + 145 * 60_000L),
            // Still-foreground app: started at 11:40 -> 20 min until now (12:00)
            UsageEventSample("com.example.sns", isForegroundStart = true, timestampMillis = now - 20 * 60_000L)
        )

        val result = GlanceEngine.computeForegroundMinutesByPackage(events, startOfDay, now)
        assertEquals(35, result["com.example.video"])
        assertEquals(20, result["com.example.sns"])
    }
}

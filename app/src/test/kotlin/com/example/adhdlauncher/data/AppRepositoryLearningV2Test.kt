package com.example.adhdlauncher.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class AppRepositoryLearningV2Test {

    private fun app(
        pkg: String,
        label: String = pkg,
        category: AppCategory = AppCategory.TOOLS,
        launchCount: Int = 0,
        lastLaunchTime: Long = 0L,
        isHidden: Boolean = false
    ) = AppInfo(
        packageName = pkg,
        activityName = "$pkg.MainActivity",
        label = label,
        iconBitmap = null,
        category = category,
        launchCount = launchCount,
        lastLaunchTime = lastLaunchTime,
        isHidden = isHidden
    )

    private fun millisAt(year: Int, monthZeroBased: Int, day: Int, hour: Int, minute: Int): Long {
        return Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, day)
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    @Test
    fun testLaunchApp_recordsMonthBomEomAndTransition() {
        val prefs = FakeSharedPreferences()
        var nowMs = millisAt(2026, Calendar.MAY, 3, 10, 0)
        val repo = AppRepository(context = null, usagePrefs = prefs, nowProvider = { nowMs })

        val appA = app("com.example.a", "App A")
        val appB = app("com.example.b", "App B")

        repo.launchApp(appA)
        nowMs += 10 * 60_000L
        repo.launchApp(appB)

        assertEquals(1, prefs.getInt("ctx_m05_com.example.a", 0))
        assertEquals(1, prefs.getInt("ctx_m05_com.example.b", 0))
        assertEquals(1, prefs.getInt("ctx_bom_com.example.a", 0))
        assertEquals(1, prefs.getInt("ctx_bom_com.example.b", 0))
        assertEquals(0, prefs.getInt("ctx_eom_com.example.a", 0))
        assertEquals(1, prefs.getInt("trn_com.example.a__com.example.b", 0))

        nowMs = millisAt(2026, Calendar.MAY, 27, 10, 0)
        repo.launchApp(appA)
        assertEquals(1, prefs.getInt("ctx_eom_com.example.a", 0))
    }

    @Test
    fun testGetTransitionSuggestion_respectsWindowAndMinEvidence() {
        val prefs = FakeSharedPreferences()
        var nowMs = millisAt(2026, Calendar.JUNE, 10, 9, 0)
        val repo = AppRepository(context = null, usagePrefs = prefs, nowProvider = { nowMs })
        repo.transitionWindowMinutes = 30

        val appA = app("com.example.mail", "Mail")
        val appB = app("com.example.calendar", "Calendar")
        val appList = listOf(appA, appB)

        // 1回目: A -> B (まだ遷移回数1のため提案しない)
        repo.launchApp(appA)
        nowMs += 5 * 60_000L
        repo.launchApp(appB)

        nowMs += 40 * 60_000L
        repo.launchApp(appA)
        assertNull(repo.getTransitionSuggestion(appList))

        // 2回目: A -> B (遷移回数2に達する)
        nowMs += 5 * 60_000L
        repo.launchApp(appB)

        // 再び A を開いた直後は B が提案される
        nowMs += 40 * 60_000L
        repo.launchApp(appA)
        nowMs += 2 * 60_000L
        assertEquals("com.example.calendar", repo.getTransitionSuggestion(appList)?.packageName)

        // デフォルトウィンドウ(30分)を超えると提案しない
        nowMs += 40 * 60_000L
        assertNull(repo.getTransitionSuggestion(appList))

        // ウィンドウを60分に広げると再び有効になる
        repo.transitionWindowMinutes = 60
        assertEquals("com.example.calendar", repo.getTransitionSuggestion(appList)?.packageName)
    }

    @Test
    fun testComputeCalendarScore_prefersCurrentMonthAndBomEom() {
        val prefs = FakeSharedPreferences()
        val nowMs = millisAt(2026, Calendar.MAY, 2, 14, 0)
        val repo = AppRepository(context = null, usagePrefs = prefs, nowProvider = { nowMs })

        prefs.edit()
            .putInt("ctx_m05_com.example.pay", 2)
            .putInt("ctx_bom_com.example.pay", 2)
            .putInt("ctx_m11_com.example.winter", 5)
            .apply()

        val payScore = repo.computeCalendarScore("com.example.pay")
        val winterScore = repo.computeCalendarScore("com.example.winter")
        assertTrue(payScore > winterScore)
        assertEquals(2 * 2 + 2 * 3, payScore)
    }

    @Test
    fun testRankAppsV2_ordersByContextCalendarAndFiltersHidden() {
        val prefs = FakeSharedPreferences()
        val nowMs = millisAt(2026, Calendar.MAY, 15, 10, 0) // 平日 10:00 -> h2
        val repo = AppRepository(context = null, usagePrefs = prefs, nowProvider = { nowMs })

        prefs.edit()
            .putInt("ctx_wkdy_h2_com.example.focus", 4)
            .putInt("ctx_m05_com.example.focus", 2)
            .putInt("ctx_wkdy_h0_com.example.night", 4)
            .apply()

        val hidden = app("com.example.hidden", "Hidden", launchCount = 99, isHidden = true)
        val night = app("com.example.night", "Night", launchCount = 5)
        val focus = app("com.example.focus", "Focus", launchCount = 3)

        val ranked = repo.rankAppsV2(listOf(hidden, night, focus))
        assertEquals(listOf("com.example.focus", "com.example.night"), ranked.map { it.packageName })
    }

    @Test
    fun testExportAndImportUsageData_preservesTransitionsAndExcludesLastPkg() {
        val prefs = FakeSharedPreferences()
        var nowMs = millisAt(2026, Calendar.MAY, 15, 10, 0)
        val repo = AppRepository(context = null, usagePrefs = prefs, nowProvider = { nowMs })

        val a = app("com.example.a", "A")
        val b = app("com.example.b", "B")
        repo.launchApp(a)
        nowMs += 60_000L
        repo.launchApp(b)
        nowMs += 40 * 60_000L
        repo.launchApp(a)
        nowMs += 60_000L
        repo.launchApp(b)

        val exported = repo.exportUsageData()
        assertFalse(exported.has("last_pkg"))
        assertFalse(exported.has("last_pkg_time"))
        assertEquals(2, exported.optInt("trn_com.example.a__com.example.b", 0))

        val restoredPrefs = FakeSharedPreferences()
        val restoredRepo = AppRepository(context = null, usagePrefs = restoredPrefs, nowProvider = { nowMs })
        val restoredCount = restoredRepo.importUsageData(exported)
        assertTrue(restoredCount >= 4)
        assertEquals(2, restoredPrefs.getInt("trn_com.example.a__com.example.b", 0))
    }
}

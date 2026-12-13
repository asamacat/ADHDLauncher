package com.example.adhdlauncher.ui.drawer

import com.example.adhdlauncher.data.AppCategory
import com.example.adhdlauncher.data.AppInfo
import com.example.adhdlauncher.data.Handedness
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DrawerGridLayoutTest {

    private fun app(index: Int) = AppInfo(
        packageName = "com.example.app$index",
        activityName = "com.example.app$index.MainActivity",
        label = "App $index",
        iconBitmap = null,
        category = AppCategory.TOOLS
    )

    @Test
    fun testArrangeDrawerGridSlots_emptyReturnsEmpty() {
        assertTrue(arrangeDrawerGridSlots(emptyList(), 4, Handedness.RIGHT).isEmpty())
        assertTrue(arrangeDrawerGridSlots(emptyList(), 4, Handedness.LEFT).isEmpty())
    }

    @Test
    fun testArrangeDrawerGridSlots_rightHandedReversesAndRightAlignsPartialRow() {
        val apps = (1..6).map(::app)
        val slots = arrangeDrawerGridSlots(apps, columns = 4, handedness = Handedness.RIGHT)
        val labels = slots.map { it?.label }
        // Row 0: [App 4, App 3, App 2, App 1] (1st at right edge)
        // Row 1: [null, null, App 6, App 5] (right-aligned)
        assertEquals(listOf("App 4", "App 3", "App 2", "App 1", null, null, "App 6", "App 5"), labels)
    }

    @Test
    fun testArrangeDrawerGridSlots_leftHandedKeepsOrderAndLeftAlignsPartialRow() {
        val apps = (1..5).map(::app)
        val slots = arrangeDrawerGridSlots(apps, columns = 3, handedness = Handedness.LEFT)
        val labels = slots.map { it?.label }
        // Row 0: [App 1, App 2, App 3]
        // Row 1: [App 4, App 5, null]
        assertEquals(listOf("App 1", "App 2", "App 3", "App 4", "App 5", null), labels)
    }

    @Test
    fun testArrangeDrawerGridSlots_exactMultipleColumnsDoesNotPadNulls() {
        val apps = (1..5).map(::app)
        val slotsRight = arrangeDrawerGridSlots(apps, columns = 5, handedness = Handedness.RIGHT)
        assertEquals(listOf("App 5", "App 4", "App 3", "App 2", "App 1"), slotsRight.map { it?.label })
    }
}

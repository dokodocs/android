package com.bhrikuty.dokodocs

import com.bhrikuty.dokodocs.core.calendar.NepaliDate
import com.bhrikuty.dokodocs.core.image.DocumentQuad
import com.bhrikuty.dokodocs.core.image.Point2D
import com.bhrikuty.dokodocs.core.l10n.stringsForLanguage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class DokoDocsUnitTests {

    @Test
    fun adMonthStartWeekdayOffsets_doNotAssumeSunday() {
        // December 2026 starts on Tuesday (offset = 2)
        assertEquals(2, NepaliDate.getAdFirstWeekdayOffset(2026, Calendar.DECEMBER))
        // January 2027 starts on Friday (offset = 5)
        assertEquals(5, NepaliDate.getAdFirstWeekdayOffset(2027, Calendar.JANUARY))
        // November 2026 starts on Sunday (offset = 0)
        assertEquals(0, NepaliDate.getAdFirstWeekdayOffset(2026, Calendar.NOVEMBER))
    }

    @Test
    fun bsMonthStartWeekdayOffsets_matchRealCalendar() {
        // 2080 Baisakh 1 = 2023-04-14 (Friday -> offset 5)
        assertEquals(5, NepaliDate.getFirstWeekdayOffset(2080, 1))
        // 2083 Mangsir 1 = 2026-11-16 (Monday -> offset 1)
        assertEquals(1, NepaliDate.getFirstWeekdayOffset(2083, 8))
        // 2083 Poush 1 = 2026-12-16 (Wednesday -> offset 3)
        assertEquals(3, NepaliDate.getFirstWeekdayOffset(2083, 9))
    }

    @Test
    fun bsAdConversionRoundTrip_isAccurateUnderDstTimezone() {
        val originalTz = TimeZone.getDefault()
        try {
            TimeZone.setDefault(TimeZone.getTimeZone("America/New_York"))
            val dec7 = Calendar.getInstance().apply {
                set(2026, Calendar.DECEMBER, 7, 12, 0, 0)
                set(Calendar.MILLISECOND, 0)
            }.time

            val bs = NepaliDate.fromDate(dec7)
            assertEquals(2083, bs.year)
            assertEquals(8, bs.month)
            assertEquals(22, bs.day)

            val roundTrip = bs.toGregorianDate()
            val rtCal = Calendar.getInstance().apply { time = roundTrip }
            assertEquals(2026, rtCal.get(Calendar.YEAR))
            assertEquals(Calendar.DECEMBER, rtCal.get(Calendar.MONTH))
            assertEquals(7, rtCal.get(Calendar.DAY_OF_MONTH))
        } finally {
            TimeZone.setDefault(originalTz)
        }
    }

    @Test
    fun stringsForLanguage_switchesEnglishAndNepaliCleanly() {
        val en = stringsForLanguage("en")
        val ne = stringsForLanguage("ne")

        assertEquals("Home", en.navHome)
        assertEquals("गृहपृष्ठ", ne.navHome)
        assertNotEquals(en.moveToFolder, ne.moveToFolder)
        assertNotEquals(en.applyPerspectiveCrop, ne.applyPerspectiveCrop)
        assertTrue(ne.selectDocumentsToMove.isNotBlank())
    }

    @Test
    fun documentQuad_scalingPreservesCoordinatesAcrossMultiPagePhotos() {
        val normQuad = DocumentQuad(
            topLeft = Point2D(0.1f, 0.1f),
            topRight = Point2D(0.9f, 0.1f),
            bottomRight = Point2D(0.9f, 0.9f),
            bottomLeft = Point2D(0.1f, 0.9f)
        )
        val scaled = normQuad.scale(1000f, 2000f)
        assertEquals(100f, scaled.topLeft.x, 0.01f)
        assertEquals(200f, scaled.topLeft.y, 0.01f)
        assertEquals(900f, scaled.bottomRight.x, 0.01f)
        assertEquals(1800f, scaled.bottomRight.y, 0.01f)
    }
}

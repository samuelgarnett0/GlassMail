package com.leumas.glassmail

import com.leumas.glassmail.domain.DateSectioner
import com.leumas.glassmail.domain.SectionKind
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class DateSectionsTest {
    private val today = LocalDate.of(2026, 12, 9) // a Wednesday
    private val s = DateSectioner(today, dailyDays = 7, weeklyWeeks = 4, monthlyMonths = 12)

    @Test fun today() = assertEquals("Today", s.sectionFor(today).label)
    @Test fun yesterday() = assertEquals("Yesterday", s.sectionFor(today.minusDays(1)).label)
    @Test fun dailyName() = assertEquals("Thursday 3 Dec", s.sectionFor(today.minusDays(6)).label)
    @Test fun weekly() {
        val sec = s.sectionFor(today.minusDays(9)) // Mon 30 Nov
        assertEquals(SectionKind.WEEK, sec.kind)
        assertEquals("Last week", sec.label)
        assertEquals(sec.key, s.sectionFor(today.minusDays(7)).key) // same week -> same section
    }
    @Test fun monthly() {
        val sec = s.sectionFor(LocalDate.of(2026, 9, 14))
        assertEquals(SectionKind.MONTH, sec.kind)
        assertEquals("September", sec.label)
    }
    @Test fun monthlyLastYear() = assertEquals("December 2025", s.sectionFor(LocalDate.of(2025, 12, 20)).label)
    @Test fun yearly() {
        val sec = s.sectionFor(LocalDate.of(2024, 5, 1))
        assertEquals(SectionKind.YEAR, sec.kind)
        assertEquals("2024", sec.label)
    }
}

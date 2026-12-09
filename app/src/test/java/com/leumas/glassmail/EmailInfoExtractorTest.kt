package com.leumas.glassmail

import com.leumas.glassmail.domain.EmailInfoExtractor
import com.leumas.glassmail.domain.LogoColor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EmailInfoExtractorTest {

    private fun money(text: String) = EmailInfoExtractor.describeMoney(text)?.label
    private fun pills(subject: String, body: String) = EmailInfoExtractor.extractPills(subject, body, maxPills = 3).map { it.label }

    @Test fun refund() = assertEquals("Refund £12.50", money("Good news: your refund of £12.50 has been processed."))
    @Test fun refundAfterAmount() = assertEquals("Refund £8.00", money("£8.00 will be refunded to your card"))
    @Test fun hourlyWage() = assertEquals("Pay £14.50/hr", money("This role pays £14.50 per hour, Monday to Friday."))
    @Test fun hourlyShort() = assertEquals("Pay £11/hr", money("Warehouse operative - £11ph - start ASAP"))
    @Test fun hourlyRange() = assertEquals("Pay £12–14/hr", money("Paying £12 - £14 an hour depending on experience"))
    @Test fun salary() = assertEquals("Pay £30,000/yr", money("Salary: £30,000 per annum plus benefits"))
    @Test fun salaryK() = assertEquals("Pay £45k", money("Competitive salary of £45k"))
    @Test fun total() = assertEquals("Total £45.99", money("Order total: £45.99 (incl. VAT)"))
    @Test fun paid() = assertEquals("Paid $20.00", money("You paid $20.00 to Spotify"))
    @Test fun due() = assertEquals("Due £120.00", money("Amount due: £120.00"))
    @Test fun offer() = assertEquals("£10 off", money("Get £10 off your next order"))
    @Test fun percentOff() = assertEquals("20% off", money("Up to 20% off everything this weekend"))
    @Test fun monthly() = assertEquals("Plan £9.99/mo", money("Your subscription will renew at £9.99/month"))

    @Test fun nearestKeywordWins() {
        // The refund is the interesting part, even though a total is mentioned first.
        assertEquals("Refund £12.00", money("Order total £40.00. We've issued a refund of £12.00 for the missing item."))
    }

    @Test fun billPills() {
        val p = pills("Your bill is ready", "Amount due: £120.00. Please pay by 12th March.")
        assertTrue(p.toString(), "Due £120.00" in p)
        assertTrue(p.toString(), "Due 12 Mar" in p)
    }

    @Test fun interview() {
        val p = pills("Interview invite", "We'd like to invite you to an interview on Tuesday 14 May at 3pm.")
        assertTrue(p.toString(), "Interview Tue 3pm" in p)
    }

    @Test fun code() = assertTrue("Code 482913" in pills("Sign in", "Your verification code is 482913"))

    @Test fun logoColourIgnoresWhiteAndPicksBrandHue() {
        val orange = 0xFFFF9900.toInt()
        val white = 0xFFFFFFFF.toInt()
        val black = 0xFF111111.toInt()
        val pixels = IntArray(400) { i -> when { i < 220 -> white; i < 300 -> black; else -> orange } }
        val c = LogoColor.dominant(pixels)
        val r = (c shr 16) and 0xFF
        val g = (c shr 8) and 0xFF
        val b = c and 0xFF
        assertTrue("expected orange, got ${Integer.toHexString(c)}", r > 200 && g in 110..190 && b < 60)
    }

    @Test fun logoColourGreyscaleGivesNone() {
        val pixels = IntArray(100) { if (it % 2 == 0) 0xFFFFFFFF.toInt() else 0xFF333333.toInt() }
        assertEquals(0, LogoColor.dominant(pixels))
    }
}

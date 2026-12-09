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

class SmartActionTest {
    private val now = java.time.LocalDateTime.of(2026, 12, 9, 12, 0) // Wednesday noon

    private fun pills(subject: String, body: String, html: String? = null, sender: String = "") =
        com.leumas.glassmail.domain.EmailInfoExtractor.extractPills(subject, body, maxPills = 4, html = html, senderEmail = sender, now = now)

    @Test fun royalMailTrackingGoesToRoyalMail() {
        val p = pills("Your parcel", "Tracking number: AB123456789GB", sender = "no-reply@royalmail.com")
        val track = p.first { it.label.startsWith("Track") }.action as com.leumas.glassmail.domain.PillAction.OpenUrl
        assertEquals("https://www.royalmail.com/track-your-item#/tracking-results/AB123456789GB", track.url)
    }

    @Test fun trackingLinkInEmailWins() {
        val html = """<a href="https://example.com/unsubscribe">x</a> <a href="https://shop.example.com/orders/track?id=42&amp;x=1">Track</a>"""
        val p = pills("Out for delivery", "Your order is out for delivery", html = html)
        val a = p.first().action as com.leumas.glassmail.domain.PillAction.OpenUrl
        assertEquals("https://shop.example.com/orders/track?id=42&x=1", a.url)
    }

    @Test fun amountCopies() {
        val p = pills("Refund", "Your refund of £12.50 has been processed")
        assertEquals(com.leumas.glassmail.domain.PillAction.Copy("£12.50"), p.first { it.label.startsWith("Refund") }.action)
    }

    @Test fun codeCopies() = assertEquals(
        com.leumas.glassmail.domain.PillAction.Copy("482913"),
        pills("Sign in", "Your verification code is 482913").first().action
    )

    @Test fun phoneCalls() {
        val p = pills("Help", "If you have questions, call us on 0800 123 4567 any time.")
        assertEquals(com.leumas.glassmail.domain.PillAction.Call("08001234567"), p.first { it.label.startsWith("Call") }.action)
    }

    @Test fun interviewToCalendar() {
        val p = pills("Interview invite", "Your interview is on Thursday at 3pm.")
        val a = p.first { it.label.startsWith("Interview") }.action as com.leumas.glassmail.domain.PillAction.AddToCalendar
        assertEquals(java.time.LocalDateTime.of(2026, 12, 10, 15, 0), a.start)
    }

    @Test fun dueDateToCalendar() {
        val p = pills("Bill", "Please pay by 12th March.")
        val a = p.first { it.label.startsWith("Due") }.action as com.leumas.glassmail.domain.PillAction.AddToCalendar
        assertEquals(java.time.LocalDate.of(2027, 3, 12), a.start.toLocalDate())
        assertTrue(a.allDay)
    }
}

class SquareLogoTest {
    @Test fun filledSquareGivesItsBackground() {
        val brown = 0xFF4A2C1D.toInt()
        val px = IntArray(48 * 48) { i -> val x = i % 48; val y = i / 48; if (x in 18..30 && y in 18..30) 0xFFFFFFFF.toInt() else brown }
        assertEquals(brown, com.leumas.glassmail.domain.LogoColor.squareBackground(px, 48, 48))
    }

    @Test fun whiteRoundedTileGivesWhite() {
        // White tile with transparent rounded corners and a dark logo touching nothing near the edge (Amazon-like).
        val px = IntArray(48 * 48) { i ->
            val x = i % 48; val y = i / 48
            val corner = (x < 5 || x > 42) && (y < 5 || y > 42)
            when {
                corner -> 0
                x in 12..36 && y in 16..30 -> 0xFF232F3E.toInt()
                else -> 0xFFFFFFFF.toInt()
            }
        }
        assertEquals(0xFFFFFFFF.toInt(), com.leumas.glassmail.domain.LogoColor.squareBackground(px, 48, 48))
    }

    @Test fun cutoutRemovesTileButKeepsLogo() {
        val white = 0xFFFFFFFF.toInt()
        val dark = 0xFF232F3E.toInt()
        // White tile, dark ring, white centre inside the ring.
        val px = IntArray(32 * 32) { i ->
            val x = i % 32; val y = i / 32
            if ((x == 10 || x == 21) && y in 10..21 || (y == 10 || y == 21) && x in 10..21) dark else white
        }
        val out = com.leumas.glassmail.domain.LogoColor.removeBackground(px, 32, 32, white)
        assertEquals(0, out[0] ushr 24)                // tile gone
        assertEquals(0xFF, out[10 * 32 + 10] ushr 24)   // logo kept
        assertEquals(0xFF, out[15 * 32 + 15] ushr 24)   // white enclosed by the logo kept
    }

    @Test fun transparentLogoHasNoBackground() {
        val px = IntArray(48 * 48) { i -> val x = i % 48; val y = i / 48; if (x in 10..38 && y in 10..38) 0xFFFF9900.toInt() else 0 }
        assertEquals(0, com.leumas.glassmail.domain.LogoColor.squareBackground(px, 48, 48))
    }
}

class UpdaterTest {
    @Test fun tagGivesVersionCode() {
        assertEquals(10L, com.leumas.glassmail.data.remote.AppUpdater.versionCodeFromTag("build-10"))
        assertEquals(null, com.leumas.glassmail.data.remote.AppUpdater.versionCodeFromTag("v0.7.0"))
    }

    @Test fun releaseNotesParse() {
        val (title, notes) = com.leumas.glassmail.data.remote.AppUpdater.parseNotes(
            "## Updates inside the app\n\n- First change\n- Second change\n"
        )
        assertEquals("Updates inside the app", title)
        assertEquals(listOf("First change", "Second change"), notes)
    }

    @Test fun changelogResourceLoads() {
        val releases = com.leumas.glassmail.domain.Changelog.releases
        assert(releases.size >= 6)
        assertEquals("0.7.0", releases.first().version)
        assert(releases.all { it.changes.isNotEmpty() })
    }
}

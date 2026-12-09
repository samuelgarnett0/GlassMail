package com.leumas.glassmail

import com.leumas.glassmail.domain.EmailHtmlFormatter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EmailHtmlFormatterTest {

    private val newsletter = """
        <html><head><meta name="viewport" content="width=600"><script>alert(1)</script></head>
        <body>
          <div style="display:none">Preheader ͏ ‌ ͏ ‌ hidden filler</div>
          <table width="600"><tr><td><p>Hello&nbsp;Sam,</p><p>Your order has shipped.</p></td></tr></table>
          <a href="https://facebook.com"><img src="https://cdn.example.com/fb.png" width="24" height="24"></a>
          <img src="https://track.example.com/open.gif" width="1" height="1">
        </body></html>
    """.trimIndent()

    @Test
    fun htmlDocumentKeepsLayoutButStripsScriptsTrackersAndForeignViewport() {
        val doc = EmailHtmlFormatter.buildHtmlDocument(newsletter)
        assertFalse(doc.contains("<script"))
        assertFalse(doc.contains("track.example.com"))
        assertFalse(doc.contains("width=600\""))
        assertTrue(doc.contains("width=device-width"))
        // Social icon keeps its own 24px size instead of being blown up to full width.
        assertTrue(doc.contains("""width="24""""))
        assertTrue(doc.contains("max-width: 100% !important"))
    }

    @Test
    fun htmlToTextKeepsParagraphsAndDropsHiddenPreheader() {
        val text = EmailHtmlFormatter.htmlToText(newsletter)
        assertFalse(text.contains("Preheader"))
        assertTrue(text.startsWith("Hello Sam,"))
        assertTrue(text.contains("\n"))
        assertTrue(text.contains("Your order has shipped."))
        assertFalse(text.contains("\n\n\n"))
    }

    @Test
    fun plainDocumentEscapesHtmlLinksUrlsAndHidesLegacyImageList() {
        val doc = EmailHtmlFormatter.buildPlainDocument(
            "a <b> c https://example.com/x\n\n[IMAGES]\nhttps://cdn.example.com/huge.png"
        )
        assertTrue(doc.contains("a &lt;b&gt; c"))
        assertTrue(doc.contains("<a href=\"https://example.com/x\">"))
        assertFalse(doc.contains("huge.png"))
    }

    @Test
    fun detectsRemoteImages() {
        assertTrue(EmailHtmlFormatter.hasRemoteImages(newsletter))
        assertFalse(EmailHtmlFormatter.hasRemoteImages("<p>no pictures</p>"))
        assertFalse(EmailHtmlFormatter.hasRemoteImages(null))
    }

    @Test
    fun cleanTextRemovesInvisibleFillers() {
        assertEquals("Hi there", EmailHtmlFormatter.cleanText("Hi​ ͏  there"))
    }
}

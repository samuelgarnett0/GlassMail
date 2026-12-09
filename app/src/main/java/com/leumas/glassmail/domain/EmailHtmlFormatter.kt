package com.leumas.glassmail.domain

import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.nodes.Entities

/**
 * Turns a stored email body into a self-contained HTML page for the reader WebView.
 *
 * HTML mail keeps its own layout (so a 24px social icon stays 24px and spacing is what the sender designed),
 * with a few fit-to-phone rules on top. Plain-text mail gets a dark page that matches the app.
 */
object EmailHtmlFormatter {

    private const val LEGACY_IMAGE_MARKER = "\n\n[IMAGES]\n"

    /** Older builds appended raw image URLs to the text body; hide them. */
    fun stripLegacyImageList(body: String): String = body.substringBefore(LEGACY_IMAGE_MARKER)

    fun hasRemoteImages(html: String?): Boolean =
        html != null && Regex("""<img[^>]+src\s*=\s*["']?https?://""", RegexOption.IGNORE_CASE).containsMatchIn(html)

    private val FitCss = """
        html, body { margin: 0 !important; padding: 0 !important; }
        body {
            padding: 14px 12px 28px !important;
            background: #ffffff;
            color: #1b1f24;
            font-family: -apple-system, Roboto, "Segoe UI", sans-serif;
            font-size: 15px;
            line-height: 1.45;
            overflow-wrap: anywhere;
            word-break: break-word;
            -webkit-text-size-adjust: 100%;
        }
        img { max-width: 100% !important; height: auto !important; }
        table { max-width: 100% !important; }
        td, th { word-break: break-word; }
        pre { white-space: pre-wrap; }
        a { color: #1a73e8; }
        blockquote { margin: 8px 0 8px 4px; padding-left: 10px; border-left: 3px solid #d0d7de; color: #57606a; }
    """.trimIndent()

    private val PlainCss = """
        html, body { margin: 0; padding: 0; background: transparent; }
        body {
            padding: 4px 18px 32px;
            color: #e6edf3;
            font-family: -apple-system, Roboto, "Segoe UI", sans-serif;
            font-size: 15px;
            line-height: 1.55;
            overflow-wrap: anywhere;
        }
        .text { white-space: pre-wrap; }
        a { color: #4fd1ff; }
    """.trimIndent()

    fun buildHtmlDocument(html: String): String {
        val doc: Document = Jsoup.parse(html)
        doc.select("script, iframe, object, embed, frame, frameset, meta[http-equiv], base, link[rel=import]").remove()
        // Invisible 1x1 tracking pixels.
        doc.select("img").forEach { img ->
            val w = img.attr("width").trim().removeSuffix("px").toIntOrNull()
            val h = img.attr("height").trim().removeSuffix("px").toIntOrNull()
            if ((w != null && w <= 2) && (h != null && h <= 2)) img.remove()
        }
        doc.select("meta[name=viewport]").remove()
        val head = doc.head()
        head.prependElement("meta").attr("name", "viewport").attr("content", "width=device-width, initial-scale=1")
        head.prependElement("meta").attr("charset", "utf-8")
        head.appendElement("style").appendText(FitCss)
        doc.outputSettings().prettyPrint(false)
        return doc.outerHtml()
    }

    fun buildPlainDocument(text: String): String {
        val escaped = Entities.escape(stripLegacyImageList(text).trim())
        val linked = Regex("""(https?://[^\s<>"]+)""").replace(escaped) { m ->
            val url = m.value
            "<a href=\"$url\">$url</a>"
        }
        return """<!DOCTYPE html><html><head><meta charset="utf-8">""" +
            """<meta name="viewport" content="width=device-width, initial-scale=1">""" +
            "<style>$PlainCss</style></head><body><div class=\"text\">$linked</div></body></html>"
    }

    /**
     * Readable text from an HTML body (for previews, search and key-info chips):
     * keeps paragraph breaks, drops hidden preheader padding and invisible filler characters.
     */
    fun htmlToText(html: String): String {
        val doc = Jsoup.parse(html)
        doc.select("style, script, head, title").remove()
        doc.select("[style~=(?i)display\\s*:\\s*none]").remove()
        doc.select("br").after("\n")
        doc.select("p, div, tr, li, h1, h2, h3, h4, h5, h6, table, blockquote").after("\n")
        val raw = doc.body()?.wholeText() ?: doc.wholeText()
        return cleanText(raw)
    }

    private val Invisible = Regex("[\\u00AD\\u034F\\u061C\\u115F\\u1160\\u17B4\\u17B5\\u180E\\u200B-\\u200F\\u202A-\\u202E\\u2060-\\u206F\\u3164\\uFEFF\\uFFA0]")

    fun cleanText(raw: String): String = raw
        .replace(Invisible, "")
        .replace(' ', ' ')
        .replace(Regex("[ \\t]+"), " ")
        .replace(Regex(" *\\n *"), "\n")
        .replace(Regex("\\n{3,}"), "\n\n")
        .trim()
}

package com.leumas.glassmail.domain

data class ExtractedKeyPill(
    val label: String,
    val isUrgent: Boolean = false
)

/**
 * Pulls the one or two facts worth seeing at a glance out of an email: a delivery slot, a code,
 * an appointment, or a sum of money *with what it is* ("Refund £12.50", "Pay £14.50/hr", "Due £120"),
 * rather than a bare amount.
 */
object EmailInfoExtractor {

    private val deliveryWindowRegex = Regex(
        """(?i)\b(?:between|from)\s+(\d{1,2}(?:[:.]\d{2})?\s*(?:am|pm)?)\s*(?:and|to|-|–)\s*(\d{1,2}(?:[:.]\d{2})?\s*(?:am|pm)?)\b"""
    )
    private val arrivingRegex = Regex(
        """(?i)\b(out for delivery|arriving (?:today|tomorrow|on \w+day)|delivered today|has been delivered|estimated delivery[^.,\n]{0,24})"""
    )
    private val trackingRegex = Regex(
        """(?i)\b(?:tracking(?:\s*(?:no|number|#|:))?|parcel\s*id)\s*[:#-]?\s*([A-Z0-9]{8,22})\b"""
    )
    private val codeRegex = Regex(
        """(?i)\b(?:code|otp|passcode|verification code|pin)\s*(?:is|:|-)?\s*(\d{4,8})\b"""
    )

    private const val MONTHS = "jan(?:uary)?|feb(?:ruary)?|mar(?:ch)?|apr(?:il)?|may|june?|july?|aug(?:ust)?|sep(?:t(?:ember)?)?|oct(?:ober)?|nov(?:ember)?|dec(?:ember)?"
    private const val DAYS = "mon(?:day)?|tue(?:s(?:day)?)?|wed(?:nesday)?|thu(?:r(?:s(?:day)?)?)?|fri(?:day)?|sat(?:urday)?|sun(?:day)?"

    private val dueDateRegex = Regex(
        """(?i)\b(?:due|pay(?:ment)? by|expires?|renews?|ends?)\s+(?:on\s+|by\s+)?((?:\d{1,2}(?:st|nd|rd|th)?\s+(?:$MONTHS))|(?:(?:$MONTHS)\s+\d{1,2}(?:st|nd|rd|th)?))\b"""
    )
    private val appointmentRegex = Regex(
        """(?i)\b(interview|appointment|meeting|booking|reservation|call|viewing|session|class|check-?in)\b[^.\n]{0,60}?\b($DAYS)\b[^.\n]{0,24}?\b(\d{1,2}(?:[:.]\d{2})?\s*(?:am|pm))"""
    )

    /** "£14.50", "$1,200", "€30k", optional range "£12 - £14". */
    private val moneyRegex = Regex(
        """([£$€])\s?(\d{1,3}(?:,\d{3})+|\d+)(?:\.(\d{1,2}))?(k\b)?(?:\s*(?:-|–|to)\s*[£$€]?\s?(\d{1,3}(?:,\d{3})+|\d+)(?:\.(\d{1,2}))?(k\b)?)?""",
        RegexOption.IGNORE_CASE
    )
    private val percentOffRegex = Regex("""(?i)\b(?:up to\s+)?(\d{1,2})\s?%\s*off\b""")

    private data class MoneyKind(val label: String?, val priority: Int, val urgent: Boolean = false)

    // Keyword checked in the text just before (and for some, just after) the amount. Higher priority wins.
    private val beforeKinds = listOf(
        Regex("""(?i)refund(?:ed)?|money back|reimburse""") to MoneyKind("Refund", 90),
        Regex("""(?i)amount due|balance due|payment due|due(?: now| today)?\s*:?$|outstanding|to pay|overdue|pay by|minimum payment""") to MoneyKind("Due", 85, urgent = true),
        Regex("""(?i)(?:hourly|pay|wage|salary|rate|earn(?:ing)?s?|stipend|compensation|paying)""") to MoneyKind("Pay", 80),
        Regex("""(?i)cashback|credit(?:ed)?|reward|gift card|voucher|bonus""") to MoneyKind("Credit", 70),
        Regex("""(?i)(?:order |grand |basket |sub)?total|amount""") to MoneyKind("Total", 60),
        Regex("""(?i)you paid|paid|payment (?:of|received)|charged|receipt|debited|spent""") to MoneyKind("Paid", 58),
        Regex("""(?i)invoice|bill|statement""") to MoneyKind("Bill", 55),
        Regex("""(?i)deposit""") to MoneyKind("Deposit", 50),
        Regex("""(?i)balance""") to MoneyKind("Balance", 48),
        Regex("""(?i)save|saving|discount""") to MoneyKind("Save", 40),
        Regex("""(?i)renew(?:s|al)?|subscription|membership|plan""") to MoneyKind("Plan", 38),
        Regex("""(?i)price|costs?|only|now|from""") to MoneyKind(null, 20)
    )

    private val rateSuffix = listOf(
        Regex("""(?i)^\s*(?:/\s*|per\s+|an?\s+|p/?\s*)?(?:hour|hr|h)\b|^\s*ph\b|^\s*p/h\b""") to "/hr",
        Regex("""(?i)^\s*(?:/\s*|per\s+|a\s+)(?:day)\b|^\s*pd\b""") to "/day",
        Regex("""(?i)^\s*(?:/\s*|per\s+|a\s+)(?:week|wk)\b|^\s*pw\b""") to "/wk",
        Regex("""(?i)^\s*(?:/\s*|per\s+|a\s+)(?:month|mo|mth)\b|^\s*(?:pcm|pm)\b""") to "/mo",
        Regex("""(?i)^\s*(?:/\s*|per\s+|a\s+)(?:year|yr|annum)\b|^\s*(?:pa|p\.a\.)\b|^\s*annually\b""") to "/yr"
    )

    /** The most informative money fact in [text], e.g. "Refund £12.50" or "Pay £14.50/hr". */
    fun describeMoney(text: String): ExtractedKeyPill? {
        var best: Pair<Int, ExtractedKeyPill>? = null
        for (m in moneyRegex.findAll(text)) {
            val symbol = m.groupValues[1]
            val amount = buildString {
                append(symbol).append(m.groupValues[2])
                if (m.groupValues[3].isNotEmpty()) append('.').append(m.groupValues[3].padEnd(2, '0'))
                if (m.groupValues[4].isNotEmpty()) append('k')
                if (m.groupValues[5].isNotEmpty()) {
                    append('–').append(m.groupValues[5])
                    if (m.groupValues[6].isNotEmpty()) append('.').append(m.groupValues[6].padEnd(2, '0'))
                    if (m.groupValues[7].isNotEmpty()) append('k')
                }
            }
            val before = text.substring((m.range.first - 48).coerceAtLeast(0), m.range.first)
                .substringAfterLast('\n')
            val after = text.substring(m.range.last + 1, (m.range.last + 1 + 32).coerceAtMost(text.length))

            val rate = rateSuffix.firstOrNull { (re, _) -> re.containsMatchIn(after) }?.second
            // The keyword nearest the amount describes it best ("Total £40, refund £12" -> refund for £12).
            var kind: MoneyKind? = null
            var kindPos = -1
            for ((re, k) in beforeKinds) {
                val hit = re.findAll(before).lastOrNull() ?: continue
                val pos = hit.range.last
                if (pos > kindPos || (pos == kindPos && k.priority > (kind?.priority ?: 0))) {
                    kind = k
                    kindPos = pos
                }
            }
            val off = Regex("""(?i)^\s*off\b""").containsMatchIn(after)
            if (kind == null && Regex("""(?i)^\s*(?:refund|has been refunded|will be refunded)""").containsMatchIn(after)) {
                kind = beforeKinds.first().second
            }

            val label = when {
                off -> "$amount off"
                rate != null -> "${if (kind?.label == null || kind.label == "Total") "Pay" else kind.label} $amount$rate"
                kind?.label != null -> "${kind.label} $amount"
                else -> amount
            }
            var score = kind?.priority ?: 10
            if (rate != null) score = maxOf(score, 80) + 5
            if (off) score = maxOf(score, 42)
            val pill = ExtractedKeyPill(label, isUrgent = kind?.urgent == true)
            if (best == null || score > best.first) best = score to pill
        }
        if (best == null || best.first < 40) {
            percentOffRegex.find(text)?.let { return ExtractedKeyPill("${it.groupValues[1]}% off") }
        }
        return best?.second
    }

    fun extractPills(subject: String, body: String, maxPills: Int = 2): List<ExtractedKeyPill> {
        val combined = "$subject\n$body"
        val pills = mutableListOf<ExtractedKeyPill>()
        fun add(p: ExtractedKeyPill?) {
            if (p != null && pills.size < maxPills && pills.none { it.label.equals(p.label, ignoreCase = true) }) pills.add(p)
        }

        codeRegex.find(combined)?.let { m -> add(ExtractedKeyPill("Code ${m.groupValues[1]}", isUrgent = true)) }

        deliveryWindowRegex.find(combined)?.let { m ->
            add(ExtractedKeyPill("Slot ${m.groupValues[1].trim()}–${m.groupValues[2].trim()}", isUrgent = true))
        }
        arrivingRegex.find(combined)?.let { m ->
            add(ExtractedKeyPill(m.groupValues[1].trim().replaceFirstChar { it.uppercase() }, isUrgent = true))
        }

        appointmentRegex.find(combined)?.let { m ->
            val what = m.groupValues[1].replaceFirstChar { it.uppercase() }
            val day = m.groupValues[2].take(3).replaceFirstChar { it.uppercase() }
            val time = m.groupValues[3].replace(" ", "").lowercase()
            add(ExtractedKeyPill("$what $day $time", isUrgent = true))
        }

        add(describeMoney(combined))

        dueDateRegex.find(combined)?.let { m ->
            val verb = m.value.trim().substringBefore(' ').lowercase()
            val label = when {
                verb.startsWith("expire") -> "Expires"
                verb.startsWith("renew") -> "Renews"
                verb.startsWith("end") -> "Ends"
                else -> "Due"
            }
            add(ExtractedKeyPill("$label ${prettyDate(m.groupValues[1])}", isUrgent = label == "Due"))
        }

        trackingRegex.find(combined)?.let { m ->
            val ref = m.groupValues[1].uppercase()
            if (ref.any { it.isDigit() }) {
                add(ExtractedKeyPill("Track ${if (ref.length > 10) "…${ref.takeLast(8)}" else ref}"))
            }
        }

        return pills
    }

    /** "12th March" -> "12 Mar", "March 12" -> "12 Mar". */
    private fun prettyDate(raw: String): String {
        val day = Regex("""\d{1,2}""").find(raw)?.value ?: return raw
        val month = Regex("""(?i)[a-z]{3,}""").findAll(raw).map { it.value }
            .firstOrNull { !it.matches(Regex("(?i)st|nd|rd|th")) } ?: return raw
        return "$day ${month.take(3).replaceFirstChar { it.uppercase() }}"
    }
}

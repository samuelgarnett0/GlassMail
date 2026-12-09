package com.leumas.glassmail.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.Month
import java.time.temporal.TemporalAdjusters

/** What tapping a key info pill does. */
sealed class PillAction {
    data class OpenUrl(val url: String) : PillAction()
    data class Copy(val text: String) : PillAction()
    data class Call(val number: String) : PillAction()
    data class AddToCalendar(
        val title: String,
        val start: LocalDateTime,
        val allDay: Boolean,
        val durationMinutes: Int = 60
    ) : PillAction()
}

data class ExtractedKeyPill(
    val label: String,
    val isUrgent: Boolean = false,
    val action: PillAction? = null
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
        """(?i)\b(?:tracking(?:\s*(?:no|number|ref(?:erence)?|id|#|:))?|parcel\s*(?:id|number|no)|consignment(?:\s*(?:no|number))?)\s*(?:is)?\s*[:#-]?\s*([A-Z0-9]{8,22})\b"""
    )
    /** Well-known tracking number shapes that need no "tracking" keyword. */
    private val carrierRefRegex = Regex("""\b([A-Z]{2}\d{9}GB|1Z[0-9A-Z]{16})\b""")
    private val hrefRegex = Regex("""(?i)href\s*=\s*["'](https?://[^"'\s]+)["']""")
    private val phoneRegex = Regex(
        """(?i)\b(?:call|phone|tel|telephone|ring|contact|helpline|mobile|whatsapp)\b[^\n\d+]{0,30}((?:\+\d{1,3}[\s-]?)?\(?0?\d{2,5}\)?[\s-]?\d{3,4}[\s-]?\d{3,4})"""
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

    fun extractPills(
        subject: String,
        body: String,
        maxPills: Int = 2,
        html: String? = null,
        senderEmail: String = "",
        now: LocalDateTime = LocalDateTime.now()
    ): List<ExtractedKeyPill> {
        val combined = "$subject\n$body"
        val trackingRef = trackingRegex.find(combined)?.groupValues?.get(1)?.uppercase()?.takeIf { r -> r.any { it.isDigit() } }
            ?: carrierRefRegex.find(combined)?.groupValues?.get(1)
        val trackingUrl = trackingLink(html, trackingRef, "$senderEmail $combined")
        val trackAction = trackingUrl?.let { PillAction.OpenUrl(it) }
        val pills = mutableListOf<ExtractedKeyPill>()
        fun add(p: ExtractedKeyPill?) {
            if (p != null && pills.size < maxPills && pills.none { it.label.equals(p.label, ignoreCase = true) }) pills.add(p)
        }

        codeRegex.find(combined)?.let { m ->
            add(ExtractedKeyPill("Code ${m.groupValues[1]}", isUrgent = true, action = PillAction.Copy(m.groupValues[1])))
        }

        deliveryWindowRegex.find(combined)?.let { m ->
            add(ExtractedKeyPill("Slot ${m.groupValues[1].trim()}–${m.groupValues[2].trim()}", isUrgent = true, action = trackAction))
        }
        arrivingRegex.find(combined)?.let { m ->
            add(ExtractedKeyPill(m.groupValues[1].trim().replaceFirstChar { it.uppercase() }, isUrgent = true, action = trackAction))
        }

        appointmentRegex.find(combined)?.let { m ->
            val what = m.groupValues[1].replaceFirstChar { it.uppercase() }
            val day = m.groupValues[2].take(3).replaceFirstChar { it.uppercase() }
            val time = m.groupValues[3].replace(" ", "").lowercase()
            val start = nextWeekdayAt(now, m.groupValues[2], m.groupValues[3])
            add(
                ExtractedKeyPill(
                    "$what $day $time",
                    isUrgent = true,
                    action = start?.let { PillAction.AddToCalendar(subject.ifBlank { what }, it, allDay = false) }
                )
            )
        }

        describeMoney(combined)?.let { pill ->
            val amount = Regex("""[£$€][\d,.]+k?""").find(pill.label)?.value
            add(if (amount != null) pill.copy(action = PillAction.Copy(amount)) else pill)
        }

        dueDateRegex.find(combined)?.let { m ->
            val verb = m.value.trim().substringBefore(' ').lowercase()
            val label = when {
                verb.startsWith("expire") -> "Expires"
                verb.startsWith("renew") -> "Renews"
                verb.startsWith("end") -> "Ends"
                else -> "Due"
            }
            val date = parseDayMonth(m.groupValues[1], now.toLocalDate())
            add(
                ExtractedKeyPill(
                    "$label ${prettyDate(m.groupValues[1])}",
                    isUrgent = label == "Due",
                    action = date?.let { PillAction.AddToCalendar("$label: ${subject.ifBlank { label }}", it.atStartOfDay(), allDay = true) }
                )
            )
        }

        if (trackingRef != null) {
            add(
                ExtractedKeyPill(
                    "Track ${if (trackingRef.length > 10) "…${trackingRef.takeLast(8)}" else trackingRef}",
                    action = trackAction ?: PillAction.Copy(trackingRef)
                )
            )
        } else if (trackingUrl != null && pills.none { it.action == trackAction }) {
            add(ExtractedKeyPill("Track parcel", action = trackAction))
        }

        phoneRegex.find(combined)?.let { m ->
            val number = m.groupValues[1].trim()
            val digits = number.count { it.isDigit() }
            if (digits in 10..13) add(ExtractedKeyPill("Call $number", action = PillAction.Call(number.filter { it.isDigit() || it == '+' })))
        }

        return pills
    }

    /**
     * Where to track a parcel: a tracking link inside the email if there is one (most retailers include it),
     * else the carrier's own tracking page for the reference, else a universal tracker.
     */
    fun trackingLink(html: String?, ref: String?, context: String): String? {
        html?.let { h ->
            hrefRegex.findAll(h).map { it.groupValues[1].replace("&amp;", "&") }
                .firstOrNull { url -> Regex("(?i)track|parcel|shipment|delivery-status|orderstatus").containsMatchIn(url) && !url.contains("unsubscribe", true) }
                ?.let { return it }
        }
        if (ref == null) return null
        val c = context.lowercase()
        return when {
            ref.matches(Regex("[A-Z]{2}\\d{9}GB")) || "royalmail" in c || "royal mail" in c ->
                "https://www.royalmail.com/track-your-item#/tracking-results/$ref"
            ref.startsWith("1Z") || "ups.com" in c -> "https://www.ups.com/track?tracknum=$ref"
            "evri" in c || "hermes" in c -> "https://www.evri.com/track/parcel/$ref"
            "dpd" in c -> "https://track.dpd.co.uk/search?reference=$ref"
            "dhl" in c -> "https://www.dhl.com/gb-en/home/tracking.html?tracking-id=$ref"
            "fedex" in c -> "https://www.fedex.com/fedextrack/?trknbr=$ref"
            "yodel" in c -> "https://www.yodel.co.uk/tracking/$ref"
            "usps" in c -> "https://tools.usps.com/go/TrackConfirmAction?tLabels=$ref"
            else -> "https://parcelsapp.com/en/tracking/$ref"
        }
    }

    /** The next [dayName] (today counts if the time hasn't passed) at [time] like "3pm" or "10:30am". */
    internal fun nextWeekdayAt(now: LocalDateTime, dayName: String, time: String): LocalDateTime? {
        val dow = DayOfWeek.entries.firstOrNull { it.name.startsWith(dayName.take(3).uppercase()) } ?: return null
        val t = parseTime(time) ?: return null
        var date = now.toLocalDate().with(TemporalAdjusters.nextOrSame(dow))
        if (date == now.toLocalDate() && t.isBefore(now.toLocalTime())) date = date.plusWeeks(1)
        return date.atTime(t)
    }

    private fun parseTime(raw: String): LocalTime? {
        val m = Regex("""(?i)(\d{1,2})(?:[:.](\d{2}))?\s*(am|pm)""").find(raw) ?: return null
        var h = m.groupValues[1].toInt()
        val min = m.groupValues[2].ifEmpty { "0" }.toInt()
        val pm = m.groupValues[3].lowercase() == "pm"
        if (h == 12) h = 0
        if (pm) h += 12
        return runCatching { LocalTime.of(h, min) }.getOrNull()
    }

    /** "12th March" / "March 12" -> that date this year, or next year if it's already passed. */
    internal fun parseDayMonth(raw: String, today: LocalDate): LocalDate? {
        val day = Regex("""\d{1,2}""").find(raw)?.value?.toInt() ?: return null
        val word = Regex("""(?i)[a-z]{3,}""").findAll(raw).map { it.value }
            .firstOrNull { !it.matches(Regex("(?i)st|nd|rd|th")) } ?: return null
        val month = Month.entries.firstOrNull { it.name.startsWith(word.take(3).uppercase()) } ?: return null
        val d = runCatching { LocalDate.of(today.year, month, day) }.getOrNull() ?: return null
        return if (d.isBefore(today.minusDays(1))) d.plusYears(1) else d
    }

    /** "12th March" -> "12 Mar", "March 12" -> "12 Mar". */
    private fun prettyDate(raw: String): String {
        val day = Regex("""\d{1,2}""").find(raw)?.value ?: return raw
        val month = Regex("""(?i)[a-z]{3,}""").findAll(raw).map { it.value }
            .firstOrNull { !it.matches(Regex("(?i)st|nd|rd|th")) } ?: return raw
        return "$day ${month.take(3).replaceFirstChar { it.uppercase() }}"
    }
}

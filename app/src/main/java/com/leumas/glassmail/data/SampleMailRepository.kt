package com.leumas.glassmail.data

import com.leumas.glassmail.model.EmailMessage
import com.leumas.glassmail.model.MailCategory
import com.leumas.glassmail.model.MailDestination
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

object SampleMailRepository {

    fun initialEmails(): List<EmailMessage> {
        val today = LocalDate.now()
        val yesterday = today.minusDays(1)
        val twoDaysAgo = today.minusDays(2)

        return listOf(
            EmailMessage(
                id = "t1",
                senderName = "Royal Mail",
                senderEmail = "tracking@royalmail.com",
                subject = "Tracked 24 delivery window confirmed",
                preview = "Your parcel is out for delivery between 11:30 and 14:30.",
                body = "Your Royal Mail Tracked 24 parcel is out for delivery today between 11:30 and 14:30.

Tracking reference: RM847291044GB
Delivery option: Leave in designated safe place if out.

You can update safe-place instructions in the Royal Mail app prior to arrival.",
                timestamp = LocalDateTime.of(today, LocalTime.of(11, 15)),
                isUnread = true,
                isStarred = true,
                category = MailCategory.UPDATES
            ),
            EmailMessage(
                id = "t2",
                senderName = "Royal Mail",
                senderEmail = "tracking@royalmail.com",
                subject = "Parcel locker drop-off update",
                preview = "Delivery preference saved for your upcoming dispatch.",
                body = "We have saved your delivery preference for your upcoming Royal Mail shipment.

Reference: RM847291044GB
Status: Ready for local delivery office dispatch.",
                timestamp = LocalDateTime.of(today, LocalTime.of(9, 45)),
                isUnread = false,
                isStarred = false,
                category = MailCategory.UPDATES
            ),
            EmailMessage(
                id = "t3",
                senderName = "VistaPrint",
                senderEmail = "offers@e.vistaprint.co.uk",
                subject = "Treat yourself to up to 50% off top picks",
                preview = "Custom flyers, business cards & promotional prints ready for order.",
                body = "Treat yourself to up to 50% off top picks across custom flyers, A5 promotional cards, and business stationery.

Code: TOPPICKS50
Offer valid until midnight Sunday.",
                timestamp = LocalDateTime.of(today, LocalTime.of(10, 6)),
                isUnread = true,
                isStarred = false,
                category = MailCategory.PROMOTIONS
            ),
            EmailMessage(
                id = "t4",
                senderName = "Clearpay",
                senderEmail = "hello@clearpay.co.uk",
                subject = "Samuel £15 off, all yours.",
                preview = "Use your £15 reward on your next eligible checkout.",
                body = "Your £15 reward is active in your Clearpay account.

Apply automatically at checkout on eligible orders over £60.",
                timestamp = LocalDateTime.of(today, LocalTime.of(9, 38)),
                isUnread = true,
                isStarred = true,
                category = MailCategory.UPDATES
            ),
            EmailMessage(
                id = "t5",
                senderName = "samuelgarnett0",
                senderEmail = "notifications@github.com",
                subject = "[samuelgarnett0/GlassMail] Build GlassMail Debug APK",
                preview = "Workflow run completed on branch main.",
                body = "GitHub Actions workflow finished running on repository samuelgarnett0/GlassMail (branch: main).

Check the Actions tab to inspect logs or download build artifacts.",
                timestamp = LocalDateTime.of(today, LocalTime.of(8, 59)),
                isUnread = true,
                isStarred = false,
                isDirectPersonal = true,
                category = MailCategory.UPDATES
            ),
            EmailMessage(
                id = "t6",
                senderName = "Steam",
                senderEmail = "noreply@steampowered.com",
                subject = "Wishlist discount alert",
                preview = "Items on your Steam wishlist are currently discounted.",
                body = "One or more games on your Steam wishlist have an active discount this week.

Sign in to your Steam client or Deck to view current store pricing.",
                timestamp = LocalDateTime.of(today, LocalTime.of(8, 20)),
                isUnread = true,
                isStarred = false,
                category = MailCategory.PROMOTIONS
            ),
            EmailMessage(
                id = "t7",
                senderName = "Amazon",
                senderEmail = "order-update@amazon.co.uk",
                subject = "Dispatch confirmation for your order",
                preview = "Your package has left the fulfilment centre.",
                body = "Your Amazon.co.uk order has been dispatched and is on its way.

Estimated arrival: Tomorrow by 9:00 PM.",
                timestamp = LocalDateTime.of(today, LocalTime.of(7, 50)),
                isUnread = false,
                isStarred = false,
                category = MailCategory.UPDATES
            ),
            EmailMessage(
                id = "y1",
                senderName = "Clearpay",
                senderEmail = "hello@clearpay.co.uk",
                subject = "Payment schedule summary",
                preview = "Upcoming instalment dates and account overview.",
                body = "Here is your instalment summary and upcoming payment schedule.",
                timestamp = LocalDateTime.of(yesterday, LocalTime.of(16, 10)),
                isUnread = false,
                isStarred = false,
                category = MailCategory.UPDATES
            ),
            EmailMessage(
                id = "y2",
                senderName = "Steam",
                senderEmail = "noreply@steampowered.com",
                subject = "Community news & updates",
                preview = "Patch notes and seasonal event announcements.",
                body = "Check out the latest patch notes and events in your library.",
                timestamp = LocalDateTime.of(yesterday, LocalTime.of(12, 5)),
                isUnread = false,
                isStarred = false,
                category = MailCategory.SOCIAL
            ),
            EmailMessage(
                id = "d1",
                senderName = "Google",
                senderEmail = "no-reply@accounts.google.com",
                subject = "Sign-in & account security notice",
                preview = "Recent account activity summary.",
                body = "Your Google account security summary is available.",
                timestamp = LocalDateTime.of(twoDaysAgo, LocalTime.of(15, 30)),
                isUnread = false,
                isStarred = false,
                category = MailCategory.UPDATES
            ),
            EmailMessage(
                id = "s1",
                senderName = "Sent: Domain & Hosting",
                senderEmail = "samuel@leumastech.co.uk",
                subject = "SSL & DNS check",
                preview = "Verified DNS records for leumastech.co.uk and leumaslaundry.co.uk.",
                body = "DNS and SSL status verified.",
                timestamp = LocalDateTime.of(today, LocalTime.of(7, 15)),
                isUnread = false,
                isStarred = false,
                destination = MailDestination.DRAFTS_SENT
            ),
            EmailMessage(
                id = "sp1",
                senderName = "Unverified Promo",
                senderEmail = "promo@bulk-sender.example",
                subject = "Limited time voucher offer",
                preview = "Promotional message filtered to Spam.",
                body = "Promotional message in Spam.",
                timestamp = LocalDateTime.of(yesterday, LocalTime.of(4, 0)),
                isUnread = true,
                isStarred = false,
                destination = MailDestination.SPAM
            )
        )
    }
}

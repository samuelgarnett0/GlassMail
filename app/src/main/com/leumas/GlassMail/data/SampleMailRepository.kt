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
            // Today stack (4 emails on same day -> stacked deck!)
            EmailMessage(
                id = "1",
                senderName = "VistaPrint",
                senderEmail = "offers@e.vistaprint.co.uk",
                subject = "Treat yourself to up to 50% off top picks",
                preview = "Custom flyers, business cards & promotional prints ready for dispatch.",
                body = "Hi Samuel,\n\nTreat yourself to up to 50% off top picks across custom flyers, folded leaflets, and promotional banners this week.",
                timestamp = LocalDateTime.of(today, LocalTime.of(10, 6)),
                isUnread = true,
                isStarred = false,
                category = MailCategory.PROMOTIONS
            ),
            EmailMessage(
                id = "2",
                senderName = "Clearpay",
                senderEmail = "hello@clearpay.co.uk",
                subject = "Samuel £15 off, all yours.",
                preview = "Use your £15 reward on your next order before midnight.",
                body = "Hi Samuel,\n\nYour £15 reward voucher is active in your account and ready to apply at checkout.",
                timestamp = LocalDateTime.of(today, LocalTime.of(9, 38)),
                isUnread = true,
                isStarred = true,
                category = MailCategory.UPDATES
            ),
            EmailMessage(
                id = "3",
                senderName = "samuelgarnett0",
                senderEmail = "notifications@github.com",
                subject = "[samuelgarnett0/GlassMail] Run completed: Build APK",
                preview = "Workflow Build GlassMail Debug APK succeeded in 1m 42s.",
                body = "Build GlassMail Debug APK completed successfully on branch main. Artifact GlassMail-debug-apk is ready to download.",
                timestamp = LocalDateTime.of(today, LocalTime.of(8, 59)),
                isUnread = true,
                isStarred = false,
                isDirectPersonal = true,
                category = MailCategory.UPDATES
            ),
            EmailMessage(
                id = "4",
                senderName = "Gemma",
                senderEmail = "gemma@family.co.uk",
                subject = "School run & dinner tonight",
                preview = "Can you pick up milk on your way back from Barnstaple?",
                body = "Hey, just checking what time you finish today—could you grab milk and bread on the way home?",
                timestamp = LocalDateTime.of(today, LocalTime.of(8, 12)),
                isUnread = true,
                isStarred = true,
                isDirectPersonal = true,
                category = MailCategory.PRIMARY
            ),

            // Yesterday stack (3 emails on same day -> stacked deck!)
            EmailMessage(
                id = "5",
                senderName = "Royal Mail",
                senderEmail = "tracking@royalmail.com",
                subject = "Your parcel is scheduled for delivery",
                preview = "Tracked 24 parcel from Weymouth Print Hub arrives tomorrow.",
                body = "Your Royal Mail Tracked 24 parcel is at your local delivery office and scheduled for delivery.",
                timestamp = LocalDateTime.of(yesterday, LocalTime.of(17, 40)),
                isUnread = false,
                isStarred = false,
                category = MailCategory.UPDATES
            ),
            EmailMessage(
                id = "6",
                senderName = "HBH Woolacotts Payroll",
                senderEmail = "payroll@hbhwoolacotts.co.uk",
                subject = "Payslip available for review",
                preview = "Your latest monthly statement has been uploaded to the portal.",
                body = "Hello Samuel, your latest payslip and shift breakdown are now ready to view.",
                timestamp = LocalDateTime.of(yesterday, LocalTime.of(14, 15)),
                isUnread = true,
                isStarred = true,
                isDirectPersonal = true,
                category = MailCategory.PRIMARY
            ),
            EmailMessage(
                id = "7",
                senderName = "Steam",
                senderEmail = "noreply@steampowered.com",
                subject = "An item on your Steam wishlist is on sale",
                preview = "Save 40% on RPG titles on your wishlist this weekend.",
                body = "Good news! One or more titles on your Steam wishlist are currently discounted.",
                timestamp = LocalDateTime.of(yesterday, LocalTime.of(11, 20)),
                isUnread = false,
                isStarred = false,
                category = MailCategory.PROMOTIONS
            ),

            // Single email day (1 email -> unstacked normal card)
            EmailMessage(
                id = "8",
                senderName = "Carrd Support",
                senderEmail = "support@carrd.co",
                subject = "SSL certificate renewed for leumastech.co.uk",
                preview = "Your custom domain SSL certificate has renewed automatically.",
                body = "Everything is set—SSL for leumastech.co.uk and leumaslaundry.co.uk renewed with zero downtime.",
                timestamp = LocalDateTime.of(twoDaysAgo, LocalTime.of(16, 5)),
                isUnread = false,
                isStarred = false,
                category = MailCategory.UPDATES
            ),

            // Drafts / Sent
            EmailMessage(
                id = "9",
                senderName = "Draft: Weymouth Unit Enquiry",
                senderEmail = "samuel@leumaslaundry.co.uk",
                subject = "Commercial laundry collection rates",
                preview = "Hi there, we are launching local collection & fold services...",
                body = "Hi there,\n\nWe are launching commercial linen and wash-and-fold collection services in Weymouth...",
                timestamp = LocalDateTime.of(today, LocalTime.of(7, 45)),
                isUnread = false,
                isStarred = false,
                destination = MailDestination.DRAFTS_SENT,
                isDraft = true
            ),
            EmailMessage(
                id = "10",
                senderName = "Sent to Mark Peters",
                senderEmail = "mark@peterscarpets.co.uk",
                subject = "Logo vector & monochrome proof",
                preview = "Attached the clean black-and-white logo files for your van.",
                body = "Hi Mark, here are the high-resolution monochrome logo concepts ready for print.",
                timestamp = LocalDateTime.of(yesterday, LocalTime.of(18, 10)),
                isUnread = false,
                isStarred = false,
                destination = MailDestination.DRAFTS_SENT,
                isDraft = false
            ),

            // Spam
            EmailMessage(
                id = "11",
                senderName = "Crypto Prize Alert",
                senderEmail = "claim@reward-hub-xyz.com",
                subject = "Claim your unclaimed wallet balance now",
                preview = "Final warning before expiration...",
                body = "Suspicious promotional spam message.",
                timestamp = LocalDateTime.of(yesterday, LocalTime.of(3, 12)),
                isUnread = true,
                isStarred = false,
                destination = MailDestination.SPAM
            )
        )
    }
}

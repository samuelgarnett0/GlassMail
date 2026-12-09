package com.leumas.glassmail

import com.leumas.glassmail.data.remote.SenderLogoLookup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SenderLogoLookupTest {

    @Test
    fun brandDomainsAreReducedToTheRegistrableDomain() {
        assertEquals("amazon.co.uk", SenderLogoLookup.extractDomain("ship-confirm@email.amazon.co.uk"))
        assertEquals("royalmail.com", SenderLogoLookup.extractDomain("no-reply@royalmail.com"))
        assertEquals("steampowered.com", SenderLogoLookup.extractDomain("noreply@steampowered.com"))
        assertEquals("vistaprint.co.uk", SenderLogoLookup.extractDomain("Hello@Mail.Vistaprint.co.uk"))
        assertEquals("github.com", SenderLogoLookup.extractDomain("notifications@github.com>"))
        // .com.au style registries
        assertEquals("example.com.au", SenderLogoLookup.extractDomain("x@news.example.com.au"))
        // a real three-label brand domain is not mistaken for a registry
        assertEquals("google.com", SenderLogoLookup.extractDomain("no-reply@accounts.google.com"))
    }

    @Test
    fun personalMailboxesHaveNoBrandDomain() {
        assertNull(SenderLogoLookup.extractDomain("friend@gmail.com"))
        assertNull(SenderLogoLookup.extractDomain("friend@outlook.com"))
        assertNull(SenderLogoLookup.extractDomain("not-an-email"))
    }

    @Test
    fun gravatarUsesNormalisedSha256AndAsks404WhenMissing() {
        val a = SenderLogoLookup.gravatarUrl("  Someone@Example.com ")
        val b = SenderLogoLookup.gravatarUrl("someone@example.com")
        assertEquals(a, b)
        assertTrue(a.contains("d=404"))
        assertTrue(Regex("avatar/[0-9a-f]{64}\\?").containsMatchIn(a))
    }
}

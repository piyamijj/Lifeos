package com.lifeos.app

import com.lifeos.app.core.safety.ChildSafety
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChildSafetyTest {
    @Test fun allowsNormalSites() {
        assertTrue(ChildSafety.isUrlAllowed("https://www.google.com"))
        assertTrue(ChildSafety.isUrlAllowed("wikipedia.org"))
        assertTrue(ChildSafety.isUrlAllowed("https://www.khanacademy.org/math"))
        assertTrue(ChildSafety.isUrlAllowed("https://www.sussex.ac.uk"))
        assertTrue(ChildSafety.isUrlAllowed("https://www.middlesex.edu"))
    }

    @Test fun blocksAdultAndGamblingHosts() {
        assertFalse(ChildSafety.isUrlAllowed("https://www.pornhub.com"))
        assertFalse(ChildSafety.isUrlAllowed("xvideos.com"))
        assertFalse(ChildSafety.isUrlAllowed("https://sex.example.com"))
        assertFalse(ChildSafety.isUrlAllowed("https://example.xxx"))
        assertFalse(ChildSafety.isUrlAllowed("https://best-casino-online.net"))
    }

    @Test fun badInputIsNotAllowed() {
        assertFalse(ChildSafety.isUrlAllowed(""))
        assertFalse(ChildSafety.isUrlAllowed("http://"))
    }

    @Test fun normalizesBareHosts() {
        assertEquals("https://example.com", ChildSafety.normalizeUrl(" example.com "))
        assertEquals("http://a.b", ChildSafety.normalizeUrl("http://a.b"))
    }
}

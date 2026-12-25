package com.lifeos.app

import com.lifeos.app.core.data.VlessDefaults
import com.lifeos.app.core.data.VlessDefaults.reconcile
import com.lifeos.app.core.data.VlessDefaults.sha256
import org.junit.Assert.assertEquals
import org.junit.Test

class VlessDefaultsTest {
    private val old = "vless://old@203.0.113.1:443"
    private val new = "vless://new@203.0.113.2:443"
    private val own = "vless://own@203.0.113.3:443"

    @Test fun ownLinkIsNeverOverwritten() {
        assertEquals(own, reconcile(own, new, sha256(old), sha256(old)).userUrl)
        assertEquals(own, reconcile(own, new, "", "").userUrl)
    }

    @Test fun savedCopyOfPreviousDefaultMovesToNewDefault() {
        assertEquals("", reconcile(old, new, sha256(old), "").userUrl)
    }

    @Test fun retiredDefaultMovesEvenWithoutRememberedHash() {
        assertEquals("", reconcile(" $old\n", new, "", "00ff, ${sha256(old).uppercase()}").userUrl)
    }

    @Test fun currentDefaultIsRememberedForTheNextUpdate() {
        assertEquals(VlessDefaults.Result("", sha256(new)), reconcile("", new, sha256(old), ""))
    }

    @Test fun buildWithoutDefaultChangesNothing() {
        assertEquals(VlessDefaults.Result(old, sha256(old)), reconcile(old, "", sha256(old), sha256(old)))
    }
}

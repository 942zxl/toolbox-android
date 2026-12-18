package com.toolbox.app.tools.qrcode

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QrResultTest {
    @Test
    fun httpUrlsAreDetected() {
        assertTrue(isHttpUrl("http://example.com"))
        assertTrue(isHttpUrl("https://example.com/path?q=1"))
        assertTrue(isHttpUrl("  HTTPS://EXAMPLE.COM  "))
    }

    @Test
    fun nonUrlsAreRejected() {
        assertFalse(isHttpUrl("example.com"))
        assertFalse(isHttpUrl("ftp://example.com"))
        assertFalse(isHttpUrl("plain text"))
        assertFalse(isHttpUrl(""))
        assertFalse(isHttpUrl("javascript:alert(1)"))
    }
}

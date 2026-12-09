package com.example.bookmarks

import com.example.bookmarks.util.UrlValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UrlValidatorTest {

    @Test
    fun `normalize adds https scheme when missing`() {
        assertEquals("https://example.com", UrlValidator.normalize("example.com"))
        assertEquals("https://example.com/path?q=1", UrlValidator.normalize("example.com/path?q=1"))
    }

    @Test
    fun `normalize keeps existing http and https scheme`() {
        assertEquals("http://example.com", UrlValidator.normalize("http://example.com"))
        assertEquals("https://example.com", UrlValidator.normalize("  https://example.com  "))
    }

    @Test
    fun `normalize rejects blank and invalid input`() {
        assertNull(UrlValidator.normalize(""))
        assertNull(UrlValidator.normalize("   "))
        assertNull(UrlValidator.normalize("not a url"))
        assertNull(UrlValidator.normalize("ftp://example.com"))
    }

    @Test
    fun `isValid accepts http https and localhost`() {
        assertTrue(UrlValidator.isValid("https://example.com"))
        assertTrue(UrlValidator.isValid("http://sub.domain.co.uk/a/b"))
        assertTrue(UrlValidator.isValid("http://localhost:8080"))
        assertTrue(UrlValidator.isValid("https://127.0.0.1"))
    }

    @Test
    fun `isValid rejects unsupported schemes and malformed hosts`() {
        assertFalse(UrlValidator.isValid("ftp://example.com"))
        assertFalse(UrlValidator.isValid("https://"))
        assertFalse(UrlValidator.isValid("javascript:alert(1)"))
        assertFalse(UrlValidator.isValid("hello"))
    }

    @Test
    fun `extractDomain strips www prefix`() {
        assertEquals("example.com", UrlValidator.extractDomain("https://www.example.com/a"))
        assertEquals("github.com", UrlValidator.extractDomain("https://github.com/x"))
    }

    @Test
    fun `faviconUrl uses https root domain`() {
        assertEquals(
            "https://example.com/favicon.ico",
            UrlValidator.faviconUrl("https://www.example.com/path"),
        )
        assertNull(UrlValidator.faviconUrl("bad-url"))
    }
}

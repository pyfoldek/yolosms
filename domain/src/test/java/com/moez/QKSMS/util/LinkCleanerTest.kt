package dev.octoshrimpy.quik.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LinkCleanerTest {
    @Test fun dropsTracking() = assertEquals(
        "https://a.ru/x?id=5#top", LinkCleaner.clean("https://a.ru/x?utm_source=sms&id=5&fbclid=1#top"))
    @Test fun dropsWholeQuery() = assertEquals("https://a.ru/", LinkCleaner.clean("https://a.ru/?utm_source=sms"))
    @Test fun keepsOthers() = assertEquals("https://a.ru/?q=1&q=2", LinkCleaner.clean("https://a.ru/?q=1&q=2"))
    @Test fun ordinaryLinkIsFine() = assertTrue(LinkCleaner.risks("https://example.com/a@b").isEmpty())
    @Test fun lookAlike() = assertTrue(LinkCleaner.Risk.PUNYCODE in LinkCleaner.risks("https://s\u0431er.ru"))
    @Test fun hiddenHost() =
        assertTrue(LinkCleaner.Risk.CREDENTIALS in LinkCleaner.risks("https://bank.ru@evil.com/login"))
    @Test fun ip() = assertTrue(LinkCleaner.Risk.IP_ADDRESS in LinkCleaner.risks("http://10.0.0.1/a"))
    @Test fun shortener() = assertTrue(LinkCleaner.Risk.SHORTENER in LinkCleaner.risks("https://clck.ru/abc"))
}

package com.shaun.salonmusical.util

import org.junit.Assert.assertEquals
import org.junit.Test

class YouTubeUtilsTest {

    @Test
    fun testExtractVideoId() {
        // Standard watch URL
        assertEquals("abcdefghijk", extractVideoId("https://www.youtube.com/watch?v=abcdefghijk"))
        // Shared URL
        assertEquals("abcdefghijk", extractVideoId("https://youtu.be/abcdefghijk"))
        // Embed URL
        assertEquals("abcdefghijk", extractVideoId("https://www.youtube.com/embed/abcdefghijk"))
        // Shorts URL
        assertEquals("abcdefghijk", extractVideoId("https://www.youtube.com/shorts/abcdefghijk"))
        // Raw ID
        assertEquals("abcdefghijk", extractVideoId("abcdefghijk"))
        // With extra params
        assertEquals("abcdefghijk", extractVideoId("https://www.youtube.com/watch?v=abcdefghijk&t=10s"))
        // Invalid
        assertEquals(null, extractVideoId("https://google.com"))
        assertEquals(null, extractVideoId("abc"))
    }

    @Test
    fun testFormatDuration() {
        assertEquals("", formatDuration(0))
        assertEquals("", formatDuration(-10))
        assertEquals("0:05", formatDuration(5))
        assertEquals("1:00", formatDuration(60))
        assertEquals("1:05", formatDuration(65))
        assertEquals("10:00", formatDuration(600))
        assertEquals("60:00", formatDuration(3600))
    }
}

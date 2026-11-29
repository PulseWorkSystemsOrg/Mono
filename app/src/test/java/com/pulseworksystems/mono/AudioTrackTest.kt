package com.pulseworksystems.mono

import com.pulseworksystems.mono.data.AudioTrack
import org.junit.Assert.assertEquals
import org.junit.Test

class AudioTrackTest {

    @Test
    fun testFormatTime() {
        assertEquals("00:00", AudioTrack.formatTime(0L))
        assertEquals("01:05", AudioTrack.formatTime(65000L))
        assertEquals("03:45", AudioTrack.formatTime(225000L))
    }

    @Test
    fun testFormatRemainingTime() {
        assertEquals("-01:30", AudioTrack.formatRemainingTime(60000L, 150000L))
        assertEquals("-00:00", AudioTrack.formatRemainingTime(100000L, 50000L))
    }
}

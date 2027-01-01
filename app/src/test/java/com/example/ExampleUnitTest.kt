package com.example

import com.example.data.normalizeTurkish
import com.example.playback.PlaylistResolver
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

  @Test
  fun `turkish normalization folds diacritics and dotless i`() {
    assertEquals("istanbul", normalizeTurkish("İstanbul"))
    assertEquals("isik", normalizeTurkish("Işık"))
    assertEquals("cagri", normalizeTurkish("Çağrı"))
    assertEquals("ozgur", normalizeTurkish("Özgür"))
    assertEquals("turku", normalizeTurkish("Türkü"))
    assertEquals("sarki", normalizeTurkish("Şarkı"))
  }

  @Test
  fun `hls detection and url sanitization work`() {
    assertTrue(PlaylistResolver.isHlsUrl("https://cdn.example.com/live/playlist.m3u8?token=1"))
    assertFalse(PlaylistResolver.isHlsUrl("https://cdn.example.com/stream.mp3"))
    assertEquals(
      "https://stream.netradyom.com/radio/8010/radio.mp3",
      PlaylistResolver.sanitizeStreamUrl("https://stream.netradyom.com/radio/8010/radio.mp3%22 ")
    )
  }
}

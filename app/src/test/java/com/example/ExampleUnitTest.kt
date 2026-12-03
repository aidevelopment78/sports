package com.example

import com.example.data.M3uParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
  @Test
  fun parseM3uPlaylist_extractsChannelsAndCategories() {
    val sampleM3u =
      """
      #EXTM3U
      #EXTINF:-1 tvg-id="cric1" tvg-logo="https://example.com/cricket.png" group-title="Live",Cricket World HD
      https://stream.example.com/cricket.m3u8
      #EXTINF:-1 tvg-id="foot1" group-title="Football",Premier Football TV
      https://stream.example.com/football.m3u8
      """.trimIndent()

    val channels = M3uParser.parse(sampleM3u, sourceName = "Test Feed")
    assertEquals(2, channels.size)
    assertEquals("Cricket World HD", channels[0].name)
    assertEquals("Cricket", channels[0].category)
    assertEquals("https://example.com/cricket.png", channels[0].logoUrl)
    assertEquals("Football", channels[1].category)
    assertTrue(channels.all { it.playlistSource == "Test Feed" })
  }
}

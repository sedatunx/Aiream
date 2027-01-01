package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.artwork.CoverArtGenerator
import com.example.artwork.CoverPatternFamily
import com.example.data.StationRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `app name matches Aiream`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    assertEquals("Aiream", context.getString(R.string.app_name))
  }

  @Test
  fun `loads all 590 stations and generates deterministic covers across all 8 pattern families`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repo = StationRepository(context)
    val stations = repo.getStations()
    assertEquals("Expected all 590 stations from radyolar_tr.json", 590, stations.size)

    val sample = stations.first()
    val specA = CoverArtGenerator.specFor(sample.streamUrl)
    val specB = CoverArtGenerator.specFor(sample.streamUrl)
    assertEquals("Cover art must be deterministic per stream_url", specA, specB)

    val familiesSeen = stations.map { CoverArtGenerator.specFor(it.streamUrl).pattern }.toSet()
    assertEquals(
      "Expected all 8 pattern families across 590 stations",
      CoverPatternFamily.entries.toSet(),
      familiesSeen
    )

    val bitmap = CoverArtGenerator.getOrCreateBitmap(
      streamUrl = sample.streamUrl,
      sizePx = 512
    )
    assertEquals(512, bitmap.width)
    assertEquals(512, bitmap.height)
    assertTrue(!bitmap.isRecycled)
  }
}

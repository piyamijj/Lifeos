package com.lifeos.app

import com.lifeos.app.feature.heartrate.PpgProcessor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.sin

class PpgProcessorTest {

    private fun synth(bpm: Double, seconds: Int, fps: Int = 30, drift: Boolean = true): Pair<List<Long>, List<Float>> {
        val n = seconds * fps
        val ts = (0 until n).map { (it * 1000L) / fps }
        val hz = bpm / 60.0
        val red = (0 until n).map {
            val t = it.toDouble() / fps
            (150 + 2 * sin(2 * PI * hz * t) + if (drift) 0.5 * t else 0.0).toFloat()
        }
        return ts to red
    }

    @Test fun estimates72Bpm() {
        val (t, r) = synth(72.0, 20)
        assertTrue(kotlin.math.abs(PpgProcessor.estimateBpm(t, r) - 72) <= 3)
    }

    @Test fun estimates110BpmWithDrift() {
        val (t, r) = synth(110.0, 20)
        assertTrue(kotlin.math.abs(PpgProcessor.estimateBpm(t, r) - 110) <= 4)
    }

    @Test fun flatSignalGivesZero() {
        val t = (0 until 600).map { it * 33L }
        assertEquals(0, PpgProcessor.estimateBpm(t, List(600) { 150f }))
    }

    @Test fun tooShortGivesZero() {
        val (t, r) = synth(72.0, 2)
        assertEquals(0, PpgProcessor.estimateBpm(t, r))
    }

    @Test fun zNormalizeHasZeroMean() {
        val z = PpgProcessor.zNormalize(listOf(1f, 2f, 3f, 4f))
        assertEquals(0.0, z.average(), 1e-5)
    }
}

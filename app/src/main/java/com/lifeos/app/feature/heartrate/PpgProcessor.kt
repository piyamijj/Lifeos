package com.lifeos.app.feature.heartrate

import kotlin.math.sqrt

/**
 * Pure-Kotlin PPG signal processing (no Android deps, unit-testable).
 * Samples are (timestampMs, averageRed). Frame rate is derived from real timestamps.
 */
object PpgProcessor {

    const val MIN_BPM = 40
    const val MAX_BPM = 200
    private const val MIN_SAMPLES = 60
    private const val MIN_DURATION_MS = 5_000L

    /** Remove slow baseline drift with a moving average, then smooth lightly. */
    fun detrend(values: List<Float>, windowSize: Int): List<Float> {
        if (values.isEmpty()) return values
        val w = windowSize.coerceAtLeast(1)
        val out = ArrayList<Float>(values.size)
        for (i in values.indices) {
            val from = maxOf(0, i - w / 2)
            val to = minOf(values.size - 1, i + w / 2)
            var sum = 0f
            for (j in from..to) sum += values[j]
            out.add(values[i] - sum / (to - from + 1))
        }
        return out
    }

    fun smooth(values: List<Float>, windowSize: Int = 3): List<Float> = detrendFree(values, windowSize)

    private fun detrendFree(values: List<Float>, w: Int): List<Float> =
        values.indices.map { i ->
            val from = maxOf(0, i - w / 2)
            val to = minOf(values.size - 1, i + w / 2)
            var s = 0f
            for (j in from..to) s += values[j]
            s / (to - from + 1)
        }

    fun zNormalize(values: List<Float>): List<Float> {
        if (values.size < 2) return values
        val mean = values.average().toFloat()
        val std = sqrt(values.map { (it - mean) * (it - mean) }.average()).toFloat()
        return if (std < 1e-6f) values.map { 0f } else values.map { (it - mean) / std }
    }

    /** Signal quality 0..1: fraction of the signal with meaningful amplitude relative to noise floor. */
    fun quality(normalized: List<Float>): Float {
        if (normalized.size < 10) return 0f
        if (normalized.all { it == 0f }) return 0f
        return sqrt(normalized.map { it * it }.average()).toFloat().coerceIn(0f, 1f)
    }

    /**
     * Estimate BPM from timestamped red samples. Returns 0 when there is not enough
     * (or not plausible) data.
     */
    fun estimateBpm(timestampsMs: List<Long>, red: List<Float>): Int {
        if (timestampsMs.size != red.size || red.size < MIN_SAMPLES) return 0
        val durationMs = timestampsMs.last() - timestampsMs.first()
        if (durationMs < MIN_DURATION_MS) return 0
        val fps = (red.size - 1) * 1000f / durationMs

        val filtered = zNormalize(smooth(detrend(red, (fps * 1.5f).toInt().coerceAtLeast(3)), 3))
        val minGapMs = 60_000f / MAX_BPM
        val peaks = ArrayList<Long>()
        for (i in 1 until filtered.size - 1) {
            val v = filtered[i]
            if (v > 0.2f && v > filtered[i - 1] && v >= filtered[i + 1]) {
                val t = timestampsMs[i]
                if (peaks.isEmpty() || t - peaks.last() >= minGapMs) peaks.add(t)
                else if (v > filtered[timestampsMs.indexOf(peaks.last())]) peaks[peaks.size - 1] = t
            }
        }
        if (peaks.size < 4) return 0
        val intervals = peaks.zipWithNext { a, b -> (b - a).toFloat() }.sorted()
        val median = intervals[intervals.size / 2]
        val bpm = (60_000f / median).toInt()
        return if (bpm in MIN_BPM..MAX_BPM) bpm else 0
    }
}

package com.lifeos.app.feature.heartrate

import androidx.camera.core.ImageProxy

/** Extracts the mean red-channel value from a YUV_420_888 camera frame (center region). */
object PpgFrame {
    fun averageRed(image: ImageProxy): Float {
        val planes = image.planes
        if (planes.size < 3) return 0f
        val w = image.width
        val h = image.height
        val yBuf = planes[0].buffer
        val uBuf = planes[1].buffer
        val vBuf = planes[2].buffer
        val yRow = planes[0].rowStride
        val uvRow = planes[1].rowStride
        val uvPix = planes[1].pixelStride
        var sum = 0.0
        var count = 0
        // Sample the central half of the frame on a coarse grid (fast enough for 30 fps).
        var y = h / 4
        while (y < 3 * h / 4) {
            var x = w / 4
            while (x < 3 * w / 4) {
                val yv = yBuf.get(y * yRow + x).toInt() and 0xFF
                val uvIndex = (y / 2) * uvRow + (x / 2) * uvPix
                val v = (vBuf.get(uvIndex).toInt() and 0xFF) - 128
                sum += (yv + 1.402 * v).coerceIn(0.0, 255.0)
                count++
                x += 8
            }
            y += 8
        }
        return if (count == 0) 0f else (sum / count).toFloat()
    }
}

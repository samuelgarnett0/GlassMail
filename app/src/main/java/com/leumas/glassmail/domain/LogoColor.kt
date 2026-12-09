package com.leumas.glassmail.domain

import kotlin.math.max
import kotlin.math.min

/**
 * Picks a logo's brand colour from its pixels: the most common *saturated* hue, ignoring transparency,
 * white backgrounds and black outlines. Returns 0 when the logo is essentially greyscale (the caller then
 * keeps its fallback colour). Pure Kotlin so it can be unit tested without Android.
 */
object LogoColor {

    private const val HUE_BINS = 18

    fun dominant(pixels: IntArray): Int {
        val weight = FloatArray(HUE_BINS)
        val sumR = FloatArray(HUE_BINS)
        val sumG = FloatArray(HUE_BINS)
        val sumB = FloatArray(HUE_BINS)
        val hsv = FloatArray(3)
        for (p in pixels) {
            val a = (p ushr 24) and 0xFF
            if (a < 128) continue
            val r = (p shr 16) and 0xFF
            val g = (p shr 8) and 0xFF
            val b = p and 0xFF
            rgbToHsv(r, g, b, hsv)
            val sat = hsv[1]
            val value = hsv[2]
            if (sat < 0.22f || value < 0.18f) continue // greys, whites, outlines
            val bin = ((hsv[0] / 360f) * HUE_BINS).toInt().coerceIn(0, HUE_BINS - 1)
            val w = sat * value
            weight[bin] += w
            sumR[bin] += r * w
            sumG[bin] += g * w
            sumB[bin] += b * w
        }
        var best = -1
        var bestWeight = 0f
        for (i in 0 until HUE_BINS) {
            if (weight[i] > bestWeight) {
                bestWeight = weight[i]
                best = i
            }
        }
        // Need a meaningful amount of colour, not a few anti-aliased edge pixels.
        if (best < 0 || bestWeight < pixels.size * 0.01f) return 0
        val r = (sumR[best] / bestWeight).toInt()
        val g = (sumG[best] / bestWeight).toInt()
        val b = (sumB[best] / bestWeight).toInt()
        return brighten(r, g, b)
    }

    /**
     * The colour a logo sits on, if it has one: a filled square or rounded tile (Hotel Chocolat's brown,
     * Amazon's white, ...). Samples a ring just inside the edges, skipping the corners so rounded tiles
     * count too, and returns the colour when nearly all of the ring is opaque and that one colour.
     * Returns 0 for logos on a transparent background.
     */
    fun squareBackground(pixels: IntArray, width: Int, height: Int): Int {
        if (width < 8 || height < 8 || pixels.size < width * height) return 0
        val inset = maxOf(1, width / 24)
        val samples = ArrayList<Int>()
        for (depth in inset..inset + 1) {
            for (step in 0..24) {
                val tx = (width * (0.2f + 0.6f * step / 24f)).toInt().coerceIn(0, width - 1)
                val ty = (height * (0.2f + 0.6f * step / 24f)).toInt().coerceIn(0, height - 1)
                samples += pixels[depth * width + tx]
                samples += pixels[(height - 1 - depth) * width + tx]
                samples += pixels[ty * width + depth]
                samples += pixels[ty * width + (width - 1 - depth)]
            }
        }
        val opaque = samples.filter { ((it ushr 24) and 0xFF) >= 220 }
        if (opaque.size < samples.size * 0.85f) return 0
        // Most common colour (coarsely bucketed), then the average of everything close to it.
        val mode = opaque.groupingBy { (it shr 4) and 0x0F0F0F }.eachCount().maxByOrNull { it.value }!!.key
        val seed = opaque.first { ((it shr 4) and 0x0F0F0F) == mode }
        val close = opaque.filter { distance(it, seed) <= 40 }
        if (close.size < samples.size * 0.8f) return 0
        val r = close.sumOf { (it shr 16) and 0xFF } / close.size
        val g = close.sumOf { (it shr 8) and 0xFF } / close.size
        val b = close.sumOf { it and 0xFF } / close.size
        return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
    }

    /**
     * Cuts a logo out of its background: flood-fills in from the edges through pixels close to [background]
     * and makes them transparent (with a soft edge), so a white or coloured tile doesn't show as a box.
     * Colour inside the logo that merely matches the background (e.g. white text) is kept.
     */
    fun removeBackground(pixels: IntArray, width: Int, height: Int, background: Int): IntArray {
        val out = pixels.copyOf()
        val visited = BooleanArray(width * height)
        val queue = ArrayDeque<Int>()
        fun consider(i: Int) {
            if (visited[i]) return
            val p = pixels[i]
            val transparent = ((p ushr 24) and 0xFF) < 40
            if (transparent || distance(p, background) <= 72) {
                visited[i] = true
                queue.addLast(i)
            }
        }
        for (x in 0 until width) { consider(x); consider((height - 1) * width + x) }
        for (y in 0 until height) { consider(y * width); consider(y * width + width - 1) }
        while (queue.isNotEmpty()) {
            val i = queue.removeFirst()
            val p = pixels[i]
            val d = distance(p, background)
            val keep = ((d - 28) / 44f).coerceIn(0f, 1f) // 0 = fully background, 1 = keep
            val a = (((p ushr 24) and 0xFF) * keep).toInt()
            out[i] = (a shl 24) or (p and 0xFFFFFF)
            val x = i % width
            val y = i / width
            if (x > 0) consider(i - 1)
            if (x < width - 1) consider(i + 1)
            if (y > 0) consider(i - width)
            if (y < height - 1) consider(i + width)
        }
        return out
    }

    private fun distance(a: Int, b: Int): Int = maxOf(
        kotlin.math.abs(((a shr 16) and 0xFF) - ((b shr 16) and 0xFF)),
        kotlin.math.abs(((a shr 8) and 0xFF) - ((b shr 8) and 0xFF)),
        kotlin.math.abs((a and 0xFF) - (b and 0xFF))
    )

    /** Lifts very dark brand colours so they still read as a glow on glass. */
    private fun brighten(r: Int, g: Int, b: Int): Int {
        val hsv = FloatArray(3)
        rgbToHsv(r, g, b, hsv)
        hsv[1] = hsv[1].coerceIn(0.4f, 0.92f)
        hsv[2] = max(hsv[2], 0.78f)
        return hsvToArgb(hsv)
    }

    internal fun rgbToHsv(r: Int, g: Int, b: Int, out: FloatArray) {
        val rf = r / 255f
        val gf = g / 255f
        val bf = b / 255f
        val mx = max(rf, max(gf, bf))
        val mn = min(rf, min(gf, bf))
        val d = mx - mn
        val h = when {
            d == 0f -> 0f
            mx == rf -> 60f * (((gf - bf) / d) % 6f)
            mx == gf -> 60f * (((bf - rf) / d) + 2f)
            else -> 60f * (((rf - gf) / d) + 4f)
        }
        out[0] = if (h < 0f) h + 360f else h
        out[1] = if (mx == 0f) 0f else d / mx
        out[2] = mx
    }

    internal fun hsvToArgb(hsv: FloatArray): Int {
        val h = hsv[0]
        val s = hsv[1]
        val v = hsv[2]
        val c = v * s
        val x = c * (1 - kotlin.math.abs((h / 60f) % 2f - 1))
        val m = v - c
        val (r1, g1, b1) = when {
            h < 60f -> Triple(c, x, 0f)
            h < 120f -> Triple(x, c, 0f)
            h < 180f -> Triple(0f, c, x)
            h < 240f -> Triple(0f, x, c)
            h < 300f -> Triple(x, 0f, c)
            else -> Triple(c, 0f, x)
        }
        val r = ((r1 + m) * 255).toInt().coerceIn(0, 255)
        val g = ((g1 + m) * 255).toInt().coerceIn(0, 255)
        val b = ((b1 + m) * 255).toInt().coerceIn(0, 255)
        return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
    }
}

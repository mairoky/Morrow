package com.example.missions

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.net.Uri
import com.example.model.MissionDifficulty
import java.io.File
import java.io.FileOutputStream
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sqrt

/**
 * Pure on-device verification helpers for QR/Barcode and Photo Spot wake-up missions.
 * Works 100% offline with zero external storage permissions.
 */
object PhotoSpotMatcher {
    private const val GRID_SIZE = 8
    private const val CELL_COUNT = GRID_SIZE * GRID_SIZE
    private const val VECTOR_LENGTH = CELL_COUNT * 4 // normalized R, G, B + mean-centered luminance per cell

    fun thresholdFor(difficulty: MissionDifficulty): Float = when (difficulty) {
        MissionDifficulty.EASY -> 0.55f
        MissionDifficulty.MEDIUM -> 0.65f
        MissionDifficulty.HARD -> 0.74f
    }

    fun matchesBarcode(expectedValue: String, scannedValue: String): Boolean {
        val cleanedScanned = scannedValue.trim()
        if (cleanedScanned.isEmpty()) return false
        val cleanedExpected = expectedValue.trim()
        return if (cleanedExpected.isEmpty()) {
            true
        } else {
            cleanedExpected == cleanedScanned
        }
    }

    /**
     * Extracts a lighting-resilient perceptual fingerprint from a Bitmap:
     * - 8x8 downsampled grid
     * - Per-cell relative RGB ratios (resilient to exposure differences)
     * - Per-cell luminance values (mean-centered during comparison for spatial structure matching)
     */
    fun extractFingerprint(bitmap: Bitmap): String {
        val scaled = Bitmap.createScaledBitmap(bitmap, GRID_SIZE, GRID_SIZE, true)
        val values = IntArray(VECTOR_LENGTH)
        var idx = 0
        for (y in 0 until GRID_SIZE) {
            for (x in 0 until GRID_SIZE) {
                val pixel = scaled.getPixel(x, y)
                val r = Color.red(pixel)
                val g = Color.green(pixel)
                val b = Color.blue(pixel)
                val lum = (0.299f * r + 0.587f * g + 0.114f * b).toInt().coerceIn(0, 255)
                val sum = (r + g + b).coerceAtLeast(1)
                values[idx++] = ((r * 255) / sum).coerceIn(0, 255)
                values[idx++] = ((g * 255) / sum).coerceIn(0, 255)
                values[idx++] = ((b * 255) / sum).coerceIn(0, 255)
                values[idx++] = lum
            }
        }
        if (scaled != bitmap) {
            scaled.recycle()
        }
        return values.joinToString(",")
    }

    /**
     * Compares two serialized fingerprints and returns a 0f..1f similarity score combining:
     * - Structural luminance correlation (55% weight) — captures scene geometry across lighting shifts
     * - Chromatic color-grid similarity (45% weight) — captures color layout of the spot
     */
    fun compareFingerprints(referenceCsv: String, candidateCsv: String): Float {
        val ref = parseFingerprint(referenceCsv) ?: return 0f
        val cand = parseFingerprint(candidateCsv) ?: return 0f

        var refLumSum = 0f
        var candLumSum = 0f
        for (cell in 0 until CELL_COUNT) {
            refLumSum += ref[cell * 4 + 3]
            candLumSum += cand[cell * 4 + 3]
        }
        val refLumMean = refLumSum / CELL_COUNT
        val candLumMean = candLumSum / CELL_COUNT

        var dot = 0f
        var refNormSq = 0f
        var candNormSq = 0f
        var chromaDiffSum = 0f

        for (cell in 0 until CELL_COUNT) {
            val base = cell * 4
            chromaDiffSum += abs(ref[base] - cand[base]) / 255f
            chromaDiffSum += abs(ref[base + 1] - cand[base + 1]) / 255f
            chromaDiffSum += abs(ref[base + 2] - cand[base + 2]) / 255f

            val rl = ref[base + 3] - refLumMean
            val cl = cand[base + 3] - candLumMean
            dot += rl * cl
            refNormSq += rl * rl
            candNormSq += cl * cl
        }

        val chromaSimilarity = (1f - (chromaDiffSum / (CELL_COUNT * 3f))).coerceIn(0f, 1f)
        val structureSimilarity = if (refNormSq < 1e-3f && candNormSq < 1e-3f) {
            // Both scenes are near-uniform; fall back to absolute brightness similarity
            (1f - abs(refLumMean - candLumMean) / 255f).coerceIn(0f, 1f)
        } else if (refNormSq < 1e-3f || candNormSq < 1e-3f) {
            0.25f
        } else {
            val cosine = (dot / (sqrt(refNormSq) * sqrt(candNormSq))).coerceIn(-1f, 1f)
            ((cosine + 1f) / 2f).coerceIn(0f, 1f)
        }

        return (structureSimilarity * 0.55f + chromaSimilarity * 0.45f).coerceIn(0f, 1f)
    }

    /**
     * Checks whether a captured frame has enough brightness (not pitch black or covered lens)
     * for unconfigured practice mode.
     */
    fun isClearScene(fingerprintCsv: String): Boolean {
        val values = parseFingerprint(fingerprintCsv) ?: return false
        var lumSum = 0f
        for (cell in 0 until CELL_COUNT) {
            lumSum += values[cell * 4 + 3]
        }
        val avgLum = lumSum / CELL_COUNT
        return avgLum >= 22f
    }

    fun saveReferenceBitmap(context: Context, bitmap: Bitmap): String {
        val dir = File(context.filesDir, "mission_spots").apply { mkdirs() }
        val file = File(dir, "reference_spot.jpg")
        val maxEdge = 480
        val scale = max(bitmap.width, bitmap.height).let { longest ->
            if (longest > maxEdge) maxEdge.toFloat() / longest.toFloat() else 1f
        }
        val toSave = if (scale < 1f) {
            Bitmap.createScaledBitmap(
                bitmap,
                (bitmap.width * scale).toInt().coerceAtLeast(1),
                (bitmap.height * scale).toInt().coerceAtLeast(1),
                true
            )
        } else {
            bitmap
        }
        FileOutputStream(file).use { out ->
            toSave.compress(Bitmap.CompressFormat.JPEG, 82, out)
        }
        if (toSave != bitmap) {
            toSave.recycle()
        }
        return file.absolutePath
    }

    fun loadReferenceBitmap(photoPath: String): Bitmap? {
        if (photoPath.isBlank()) return null
        val file = File(photoPath)
        if (!file.exists()) return null
        return runCatching { BitmapFactory.decodeFile(file.absolutePath) }.getOrNull()
    }

    fun loadBitmapFromUri(context: Context, uri: Uri): Bitmap? {
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
            var sampleSize = 1
            val longest = max(bounds.outWidth, bounds.outHeight)
            while (longest / sampleSize > 960) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            }
        }.getOrNull()
    }

    private fun parseFingerprint(csv: String): FloatArray? {
        if (csv.isBlank()) return null
        val parts = csv.split(",")
        if (parts.size != VECTOR_LENGTH) return null
        val out = FloatArray(VECTOR_LENGTH)
        for (i in 0 until VECTOR_LENGTH) {
            out[i] = parts[i].toFloatOrNull() ?: return null
        }
        return out
    }
}

package com.haydaybot.service

import android.content.Context
import android.graphics.Bitmap
import android.graphics.PointF
import android.graphics.Rect
import android.util.Log
import org.opencv.android.OpenCVLoader
import org.opencv.android.Utils
import org.opencv.core.*
import org.opencv.imgcodecs.Imgcodecs
import org.opencv.imgproc.Imgproc
import java.io.File
import java.io.IOException

/**
 * OpenCV template matching — Android port of the Python image_recognition module.
 *
 * Templates can be overridden on-device in the app's external files directory,
 * with bundled assets used as fallbacks.
 */
class VisionEngine(private val context: Context) {

    companion object {
        private const val TAG = "VisionEngine"
        @Volatile
        private var openCvInitialized = false
    }

    data class MatchResult(
        val name: String,
        val confidence: Float,
        val rect: Rect,
    ) {
        val center: PointF get() = PointF(
            (rect.left + rect.width() / 2f),
            (rect.top  + rect.height() / 2f)
        )
    }

    private val templateCache = HashMap<String, Mat>()
    private val confidenceThreshold = 0.80f

    init {
        if (!openCvInitialized) {
            synchronized(VisionEngine::class.java) {
                if (!openCvInitialized) {
                    check(OpenCVLoader.initLocal()) { "Không thể khởi tạo OpenCV." }
                    openCvInitialized = true
                }
            }
        }
    }

    // ── Public API ────────────────────────────────────────────────────────────

    fun find(screen: Bitmap, category: String, name: String): MatchResult? {
        val screenMat = bitmapToMat(screen)
        return try {
            val tplMat = loadTemplate(category, name) ?: return null
            matchSingle(screenMat, tplMat, name, confidenceThreshold)
        } finally {
            screenMat.release()
        }
    }

    fun findAll(screen: Bitmap, category: String, name: String): List<MatchResult> {
        val screenMat = bitmapToMat(screen)
        return try {
            val tplMat = loadTemplate(category, name) ?: return emptyList()
            matchAll(screenMat, tplMat, name, confidenceThreshold)
        } finally {
            screenMat.release()
        }
    }

    fun findAny(screen: Bitmap, category: String, names: List<String>): MatchResult? {
        for (name in names) {
            val result = find(screen, category, name)
            if (result != null) return result
        }
        return null
    }

    fun pixelColor(screen: Bitmap, x: Int, y: Int): Triple<Int, Int, Int> {
        val px = screen.getPixel(x, y)
        return Triple(
            android.graphics.Color.red(px),
            android.graphics.Color.green(px),
            android.graphics.Color.blue(px)
        )
    }

    // ── Template loading ──────────────────────────────────────────────────────

    private fun loadTemplate(category: String, name: String): Mat? {
        val key = "$category/$name"
        templateCache[key]?.let { return it }

        val templateRoot = context.getExternalFilesDir("templates")
        val templateFile = templateRoot?.let { File(it, "$key.png") }
        val bytes = if (templateFile?.isFile == true) {
            templateFile.readBytes()
        } else {
            try {
                context.assets.open("templates/$key.png").use { it.readBytes() }
            } catch (_: IOException) {
                return null
            }
        }

        val encoded = MatOfByte(*bytes)
        val mat = try {
            Imgcodecs.imdecode(encoded, Imgcodecs.IMREAD_COLOR)
        } finally {
            encoded.release()
        }
        if (mat.empty()) {
            mat.release()
            Log.w(TAG, "Ảnh mẫu không hợp lệ: $key")
            return null
        }
        templateCache[key] = mat
        return mat
    }

    // ── Matching ──────────────────────────────────────────────────────────────

    private fun matchSingle(
        screen: Mat, tpl: Mat, name: String, threshold: Float
    ): MatchResult? {
        if (tpl.cols() > screen.cols() || tpl.rows() > screen.rows()) return null
        val result = Mat()
        try {
            Imgproc.matchTemplate(screen, tpl, result, Imgproc.TM_CCOEFF_NORMED)
            val mmr = Core.minMaxLoc(result)
            if (mmr.maxVal >= threshold) {
                val loc = mmr.maxLoc
                val rect = Rect(
                    loc.x.toInt(), loc.y.toInt(),
                    loc.x.toInt() + tpl.cols(), loc.y.toInt() + tpl.rows()
                )
                return MatchResult(name, mmr.maxVal.toFloat(), rect)
            }
            return null
        } finally {
            result.release()
        }
    }

    private fun matchAll(
        screen: Mat, tpl: Mat, name: String, threshold: Float
    ): List<MatchResult> {
        if (tpl.cols() > screen.cols() || tpl.rows() > screen.rows()) return emptyList()
        val result = Mat()
        try {
            Imgproc.matchTemplate(screen, tpl, result, Imgproc.TM_CCOEFF_NORMED)

            val matches = mutableListOf<MatchResult>()
            val data = FloatArray(1)
            for (row in 0 until result.rows()) {
                for (col in 0 until result.cols()) {
                    result.get(row, col, data)
                    if (data[0] >= threshold) {
                        val rect = Rect(col, row, col + tpl.cols(), row + tpl.rows())
                        matches.add(MatchResult(name, data[0], rect))
                    }
                }
            }
            return nms(matches, 0.3f)
        } finally {
            result.release()
        }
    }

    // ── Non-maximum suppression ───────────────────────────────────────────────

    private fun nms(matches: List<MatchResult>, iouThreshold: Float): List<MatchResult> {
        val sorted = matches.sortedByDescending { it.confidence }.toMutableList()
        val keep   = mutableListOf<MatchResult>()
        while (sorted.isNotEmpty()) {
            val best = sorted.removeAt(0)
            keep.add(best)
            sorted.removeAll { iou(best.rect, it.rect) >= iouThreshold }
        }
        return keep
    }

    private fun iou(a: Rect, b: Rect): Float {
        val inter = Rect(
            maxOf(a.left, b.left), maxOf(a.top, b.top),
            minOf(a.right, b.right), minOf(a.bottom, b.bottom)
        )
        if (inter.width() <= 0 || inter.height() <= 0) return 0f
        val ia = inter.width().toFloat() * inter.height()
        val ua = a.width() * a.height() + b.width() * b.height() - ia
        return ia / ua
    }

    // ── Util ──────────────────────────────────────────────────────────────────

    private fun bitmapToMat(bmp: Bitmap): Mat {
        val mat = Mat()
        Utils.bitmapToMat(bmp, mat)
        Imgproc.cvtColor(mat, mat, Imgproc.COLOR_RGBA2BGR)
        return mat
    }

    fun release() {
        templateCache.values.forEach(Mat::release)
        templateCache.clear()
    }
}

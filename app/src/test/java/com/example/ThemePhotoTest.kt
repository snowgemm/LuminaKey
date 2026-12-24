package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import com.example.data.PhotoPixels
import com.example.ui.theme.LuminaThemeRow
import com.example.ui.theme.LuminaThemes
import com.example.ui.theme.MIN_TEXT_CONTRAST
import com.example.ui.theme.contrast
import com.example.ui.theme.keyboardBands
import com.example.ui.theme.photoCrop
import com.example.ui.theme.photoShade
import com.example.ui.theme.shadeColor
import com.example.ui.theme.toHex
import kotlin.math.abs
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.GraphicsMode

/** Đo độ tương phản trên điểm ảnh thật của từng ảnh, đúng chỗ chữ nằm trên bàn phím rộng 360 dp. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ThemePhotoTest {
    private val context: Context get() = RuntimeEnvironment.getApplication()

    /** Một hàng chữ: mép trên, mép dưới tính theo dp và nền phím nằm giữa ảnh và chữ. */
    private class Line(val name: String, val top: Float, val bottom: Float, val surface: Color)

    @Test
    fun textIsReadableOnTheRealPixelsOfEveryPhoto() {
        val problems = LuminaThemes.all.flatMap { row -> listOf(true, false).flatMap { measure(row, numberRow = it) } }
        assertTrue(problems.joinToString("\n"), problems.isEmpty())
    }

    @Test
    fun placeholderColorIsTheAverageOfThePhoto() {
        LuminaThemes.all.forEach { row ->
            val photo = checkNotNull(row.tokens.photo)
            val pixels = pixelsOf(photo.res, 108, 144)
            val average = Color(
                pixels.map { Color(it).red }.average().toFloat(),
                pixels.map { Color(it).green }.average().toFloat(),
                pixels.map { Color(it).blue }.average().toFloat()
            )
            val off = maxOf(abs(average.red - photo.average.red), abs(average.green - photo.average.green), abs(average.blue - photo.average.blue))
            assertTrue("${row.id}: ảnh ${average.toHex()}, đang ghi ${photo.average.toHex()}", off < 0.03f)
        }
    }

    private fun decode(res: Int): Bitmap = BitmapFactory.decodeResource(context.resources, res, BitmapFactory.Options().apply { inScaled = false })

    private fun pixelsOf(res: Int, width: Int, height: Int): IntArray {
        val small = Bitmap.createScaledBitmap(decode(res), width, height, true)
        return IntArray(width * height).also { small.getPixels(it, 0, width, 0, 0, width, height) }
    }

    private fun measure(row: LuminaThemeRow, numberRow: Boolean): List<String> {
        val tokens = row.tokens
        val photo = checkNotNull(tokens.photo)
        val bitmap = decode(photo.res)
        val all = IntArray(bitmap.width * bitmap.height).also { bitmap.getPixels(it, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height) }

        val numbers = if (numberRow) 44.6f else 0f
        val keysTop = 54f + numbers
        val height = keysTop + 4 * 54f + 16f
        val lines = buildList {
            add(Line("gợi ý", 12f, 42f, Color.Transparent))
            if (numberRow) add(Line("hàng số", 60f, 92f, Color.Transparent))
            repeat(4) { at ->
                val top = keysTop + at * 54f + 3.5f
                add(Line("chữ cái hàng ${at + 1}", top, top + 47f, tokens.key))
                add(Line("phím chức năng hàng ${at + 1}", top, top + 47f, tokens.fnKey))
            }
        }
        val crop = photoCrop(bitmap.width, bitmap.height, 360f, height, photo.vertical, photo.zoom)
        val bands = keyboardBands(tokens, Size(360f, height), height - keysTop, panel = false)
        val shade = photoShade(PhotoPixels.of(bitmap), crop, tokens, photo.scrimTop, photo.scrimBottom, bands)

        fun alphaAt(y: Float): Float {
            val next = shade.indexOfFirst { it.first >= y }
            if (next <= 0) return if (next == 0) shade.first().second else shade.last().second
            val (from, a) = shade[next - 1]
            val (to, b) = shade[next]
            return a + (b - a) * ((y - from) / (to - from).coerceAtLeast(1e-6f))
        }

        return lines.mapNotNull { line ->
            val ratios = ArrayList<Float>()
            val y0 = ((crop.top + crop.height * line.top / height) * bitmap.height).toInt()
            val y1 = ((crop.top + crop.height * line.bottom / height) * bitmap.height).toInt()
            for (y in y0 until y1 step 2) {
                val veil = shadeColor(tokens).copy(alpha = alphaAt(((y + 0.5f) / bitmap.height - crop.top) / crop.height))
                for (x in 0 until bitmap.width step 2) {
                    val back = line.surface.compositeOver(veil.compositeOver(Color(all[y * bitmap.width + x])))
                    ratios += contrast(tokens.ink, back)
                }
            }
            ratios.sort()
            val low = ratios[ratios.size / 20]
            if (low >= MIN_TEXT_CONTRAST) null else "${row.id}, ${line.name}: ${"%.2f".format(low)}"
        }
    }
}

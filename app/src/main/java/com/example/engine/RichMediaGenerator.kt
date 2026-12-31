package com.example.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Pure-Kotlin on-device rich media generator for LuminaKey:
 * - Crisp Vietnamese PNG Stickers (cached locally)
 * - Emoji Kitchen 2-emoji mashup PNGs (cached locally)
 * - Genuine multi-frame GIF89a animated reaction GIFs (zero external API keys, works offline!)
 */
object RichMediaGenerator {

    fun renderStickerPng(context: Context, template: StickerTemplate): File {
        val dir = File(context.filesDir, "generated_media/stickers").apply { mkdirs() }
        val file = File(dir, "sticker_${template.id}.png")
        if (file.exists() && file.length() > 100L) return file

        val size = 384
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        try {
            val canvas = Canvas(bitmap)

            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, 0f, size.toFloat(), size.toFloat(),
                    template.startColorHex.toInt(),
                    template.endColorHex.toInt(),
                    Shader.TileMode.CLAMP
                )
            }
            val cardRect = RectF(18f, 24f, size - 18f, size - 24f)
            canvas.drawRoundRect(cardRect, 58f, 58f, bgPaint)

            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 6f
                color = Color.argb(120, 255, 255, 255)
            }
            canvas.drawRoundRect(cardRect, 58f, 58f, borderPaint)

            val emojiPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = 148f
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(template.emoji, size / 2f, size * 0.53f, emojiPaint)

            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = template.textColorHex.toInt()
                textSize = 42f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
                setShadowLayer(4f, 0f, 2f, Color.argb(100, 0, 0, 0))
            }
            canvas.drawText(template.caption, size / 2f, size * 0.80f, textPaint)

            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
            }
        } finally {
            if (!bitmap.isRecycled) bitmap.recycle()
        }
        return file
    }

    fun renderEmojiKitchenPng(context: Context, emojiA: String, emojiB: String): File {
        val dir = File(context.filesDir, "generated_media/kitchen").apply { mkdirs() }
        val safeId = "${emojiA.hashCode()}_${emojiB.hashCode()}".replace('-', 'n')
        val file = File(dir, "kitchen_$safeId.png")
        if (file.exists() && file.length() > 100L) return file

        val size = 360
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        try {
            val canvas = Canvas(bitmap)

            // Soft glossy circular badge
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, 0f, size.toFloat(), size.toFloat(),
                    Color.argb(245, 240, 249, 255),
                    Color.argb(245, 224, 242, 254),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRoundRect(RectF(16f, 16f, size - 16f, size - 16f), 88f, 88f, bgPaint)

            val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 6f
                color = Color.argb(110, 14, 116, 144)
            }
            canvas.drawRoundRect(RectF(16f, 16f, size - 16f, size - 16f), 88f, 88f, ringPaint)

            // Base emoji prominent in center-left
            val mainPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = 176f
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(emojiA, size * 0.44f, size * 0.68f, mainPaint)

            // Partner emoji layered as dynamic badge in top-right + subtle mini sparkle bottom-left
            val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = 104f
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(emojiB, size * 0.72f, size * 0.42f, accentPaint)

            val miniPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = 58f
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(emojiB, size * 0.22f, size * 0.30f, miniPaint)

            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
            }
        } finally {
            if (!bitmap.isRecycled) bitmap.recycle()
        }
        return file
    }

    fun renderAnimatedReactionGif(context: Context, template: GifReactionTemplate): File {
        val dir = File(context.filesDir, "generated_media/gifs").apply { mkdirs() }
        val file = File(dir, "gif_${template.id}.gif")
        if (file.exists() && file.length() > 200L) return file

        val width = 180
        val height = 140
        val frameCount = 6
        val frames = ArrayList<IntArray>(frameCount)

        for (frameIdx in 0 until frameCount) {
            val phase = frameIdx.toFloat() / frameCount.toFloat()
            val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val pixels = IntArray(width * height)
            try {
                val canvas = Canvas(bmp)

                canvas.drawColor(template.bgColorHex.toInt())

                val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 4f
                    color = template.accentColorHex.toInt()
                }
                canvas.drawRoundRect(RectF(4f, 4f, width - 4f, height - 4f), 20f, 20f, borderPaint)

                val angle = phase * 2.0 * PI
                val dy = when (template.style) {
                    GifAnimStyle.BOUNCE -> (-sin(angle) * 10.0).toFloat()
                    GifAnimStyle.WAVE -> (sin(angle) * 6.0).toFloat()
                    else -> 0f
                }
                val scale = when (template.style) {
                    GifAnimStyle.PULSE -> (1.0 + 0.14 * sin(angle)).toFloat()
                    else -> 1.0f
                }

                // Orbiting accent emojis
                val orbitX = (cos(angle) * 44.0).toFloat()
                val orbitY = (sin(angle) * 14.0).toFloat()
                val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    textSize = 24f
                    textAlign = Paint.Align.CENTER
                }
                canvas.drawText(template.accentEmoji, width / 2f + orbitX, 34f + orbitY * 0.4f, accentPaint)
                canvas.drawText(template.accentEmoji, width / 2f - orbitX, 34f - orbitY * 0.4f, accentPaint)

                // Main emoji
                canvas.save()
                canvas.translate(width / 2f, height * 0.56f + dy)
                canvas.scale(scale, scale)
                val mainPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    textSize = 54f
                    textAlign = Paint.Align.CENTER
                }
                canvas.drawText(template.emoji, 0f, 16f, mainPaint)
                canvas.restore()

                // Caption
                val captionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = template.accentColorHex.toInt()
                    textSize = 18f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    textAlign = Paint.Align.CENTER
                }
                canvas.drawText(template.caption, width / 2f, height - 14f, captionPaint)

                bmp.getPixels(pixels, 0, width, 0, 0, width, height)
            } finally {
                if (!bmp.isRecycled) bmp.recycle()
            }
            frames.add(pixels)
        }

        val gifBytes = encodeGif89a(frames, width, height, delayCs = 14)
        FileOutputStream(file).use { it.write(gifBytes) }
        return file
    }

    /**
     * Generates an instant custom animated GIF89a from arbitrary user text (works 100% offline).
     */
    fun renderCustomTextGif(
        context: Context,
        rawText: String,
        styleIndex: Int = 0
    ): File {
        val clean = rawText.trim().take(24).ifEmpty { "Chào bạn" }
        val presets = arrayOf(
            Triple(0xFF1A103D.toInt(), 0xFF38BDF8.toInt(), "✨"),
            Triple(0xFF3B0764.toInt(), 0xFFF472B6.toInt(), "💖"),
            Triple(0xFF064E3B.toInt(), 0xFF34D399.toInt(), "🔥"),
            Triple(0xFF431407.toInt(), 0xFFFBBF24.toInt(), "🎉")
        )
        val (bgHex, accentHex, badgeEmoji) = presets[styleIndex.mod(presets.size)]
        val style = when (styleIndex.mod(3)) {
            0 -> GifAnimStyle.BOUNCE
            1 -> GifAnimStyle.PULSE
            else -> GifAnimStyle.WAVE
        }
        val hash = "${clean}_${styleIndex}".hashCode().toString().replace('-', 'n')
        return renderAnimatedReactionGif(
            context,
            GifReactionTemplate(
                id = "custom_$hash",
                emoji = badgeEmoji,
                accentEmoji = badgeEmoji,
                caption = clean,
                keywords = clean,
                bgColorHex = bgHex.toLong() and 0xFFFFFFFFL,
                accentColorHex = accentHex.toLong() and 0xFFFFFFFFL,
                style = style
            )
        )
    }

    /**
     * Pure-Kotlin standards-compliant GIF89a animated image encoder (64-color uniform 4x4x4 RGB palette
     * + NETSCAPE2.0 infinite loop extension + LZW compression). Zero native deps, testable on JVM.
     */
    fun encodeGif89a(
        frames: List<IntArray>,
        width: Int,
        height: Int,
        delayCs: Int = 14
    ): ByteArray {
        val out = ByteArrayOutputStream(width * height)

        // 1. Header: GIF89a
        out.write("GIF89a".toByteArray(Charsets.US_ASCII))

        // 2. Logical Screen Descriptor (64-color global color table -> packed = 0xD5: GCT=1, CR=5, Sort=0, Size=5 -> 2^6=64)
        writeShortLE(out, width)
        writeShortLE(out, height)
        out.write(0xD5) // Global color table flag + size 64 colors (2^(5+1))
        out.write(0x00) // Background color index
        out.write(0x00) // Pixel aspect ratio

        // 3. Global Color Table (64 entries = 4x4x4 uniform RGB cube)
        val levels = intArrayOf(0, 85, 170, 255)
        for (r in 0..3) {
            for (g in 0..3) {
                for (b in 0..3) {
                    out.write(levels[r])
                    out.write(levels[g])
                    out.write(levels[b])
                }
            }
        }

        // 4. NETSCAPE2.0 Application Extension for infinite animation looping
        out.write(0x21)
        out.write(0xFF)
        out.write(11)
        out.write("NETSCAPE2.0".toByteArray(Charsets.US_ASCII))
        out.write(3)
        out.write(1)
        writeShortLE(out, 0) // 0 = loop forever
        out.write(0)

        // 5. Write each frame
        val indexed = ByteArray(width * height)
        for (pixels in frames) {
            // Graphic Control Extension
            out.write(0x21)
            out.write(0xF9)
            out.write(4)
            out.write(0x04) // Disposal: do not dispose
            writeShortLE(out, delayCs)
            out.write(0x00) // Transparent color index (unused)
            out.write(0x00) // Block terminator

            // Image Descriptor
            out.write(0x2C)
            writeShortLE(out, 0)
            writeShortLE(out, 0)
            writeShortLE(out, width)
            writeShortLE(out, height)
            out.write(0x00) // No local color table

            // Quantize ARGB pixels -> 6-bit 4x4x4 RGB palette index
            for (i in indexed.indices) {
                val argb = pixels[i]
                val r = ((argb shr 16) and 0xFF) * 3 / 255
                val g = ((argb shr 8) and 0xFF) * 3 / 255
                val b = (argb and 0xFF) * 3 / 255
                indexed[i] = ((r shl 4) or (g shl 2) or b).toByte()
            }

            // LZW Compressed Image Data (minCodeSize = 6 for 64 colors)
            writeLzwData(out, indexed, minCodeSize = 6)
        }

        // 6. GIF Trailer
        out.write(0x3B)
        return out.toByteArray()
    }

    private fun writeLzwData(out: ByteArrayOutputStream, pixels: ByteArray, minCodeSize: Int) {
        out.write(minCodeSize)
        val clearCode = 1 shl minCodeSize
        val eoiCode = clearCode + 1
        var codeSize = minCodeSize + 1
        var nextCode = eoiCode + 1

        val bitBuf = BitSubBlockWriter(out)
        val dict = HashMap<Int, Int>(4096)

        bitBuf.writeBits(clearCode, codeSize)
        if (pixels.isEmpty()) {
            bitBuf.writeBits(eoiCode, codeSize)
            bitBuf.finish()
            return
        }

        var prefix = pixels[0].toInt() and 0xFF
        for (i in 1 until pixels.size) {
            val k = pixels[i].toInt() and 0xFF
            val key = (prefix shl 8) or k
            val match = dict[key]
            if (match != null) {
                prefix = match
            } else {
                bitBuf.writeBits(prefix, codeSize)
                if (nextCode < 4096) {
                    dict[key] = nextCode
                    nextCode++
                    if (nextCode > (1 shl codeSize) && codeSize < 12) {
                        codeSize++
                    }
                } else {
                    bitBuf.writeBits(clearCode, codeSize)
                    dict.clear()
                    codeSize = minCodeSize + 1
                    nextCode = eoiCode + 1
                }
                prefix = k
            }
        }

        bitBuf.writeBits(prefix, codeSize)
        bitBuf.writeBits(eoiCode, codeSize)
        bitBuf.finish()
    }

    private class BitSubBlockWriter(private val out: ByteArrayOutputStream) {
        private val block = ByteArray(255)
        private var blockPos = 0
        private var bitAcc = 0
        private var bitCount = 0

        fun writeBits(code: Int, size: Int) {
            bitAcc = bitAcc or (code shl bitCount)
            bitCount += size
            while (bitCount >= 8) {
                emitByte(bitAcc and 0xFF)
                bitAcc = bitAcc ushr 8
                bitCount -= 8
            }
        }

        fun finish() {
            if (bitCount > 0) {
                emitByte(bitAcc and 0xFF)
            }
            if (blockPos > 0) {
                out.write(blockPos)
                out.write(block, 0, blockPos)
                blockPos = 0
            }
            out.write(0) // Sub-block terminator
        }

        private fun emitByte(b: Int) {
            block[blockPos++] = b.toByte()
            if (blockPos == 255) {
                out.write(255)
                out.write(block, 0, 255)
                blockPos = 0
            }
        }
    }

    private fun writeShortLE(out: ByteArrayOutputStream, value: Int) {
        out.write(value and 0xFF)
        out.write((value ushr 8) and 0xFF)
    }
}

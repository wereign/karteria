package com.wereign.karteria

import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.test.Test
import org.jetbrains.skia.Canvas
import org.jetbrains.skia.Data
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.RRect
import org.jetbrains.skia.Surface
import org.jetbrains.skia.svg.SVGDOM

/** Renders the Windows icon files from icon/karteria.svg to build/look. The README says where they go. */
class IconSheet {
    private val drawing = SVGDOM(Data.makeFromBytes(File("../icon/karteria.svg").readBytes()))

    @Test
    fun renderTheWindowsIcon() {
        val folder = File("build/look").apply { mkdirs() }
        File(folder, "icon.png").writeBytes(png(256))
        File(folder, "karteria.ico").writeBytes(ico(listOf(16, 20, 24, 32, 40, 48, 64, 96, 128, 256)))
        File(folder, "icon-sizes.png").writeBytes(
            image(260, 116) {
                var x = 10f
                for (size in listOf(16, 32, 48, 96)) {
                    save()
                    translate(x, 10f)
                    drawIcon(size)
                    restore()
                    x += size + 16
                }
            },
        )
    }

    /** The middle 72 of the drawing's 108 units, as Android shows it, with rounded corners. */
    private fun Canvas.drawIcon(size: Int) {
        clipRRect(RRect.makeLTRB(0f, 0f, size.toFloat(), size.toFloat(), size * 0.24f), true)
        scale(size / 72f, size / 72f)
        translate(-18f, -18f)
        drawing.setContainerSize(108f, 108f)
        drawing.render(this)
    }

    private fun png(size: Int) = image(size, size) { drawIcon(size) }

    private fun image(width: Int, height: Int, draw: Canvas.() -> Unit): ByteArray {
        val surface = Surface.makeRasterN32Premul(width, height)
        surface.canvas.draw()
        return checkNotNull(surface.makeImageSnapshot().encodeToData(EncodedImageFormat.PNG)).bytes
    }

    /** An .ico file is a small table of sizes followed by one PNG for each. */
    private fun ico(sizes: List<Int>): ByteArray {
        val images = sizes.map(::png)
        val table = ByteBuffer.allocate(6 + 16 * sizes.size).order(ByteOrder.LITTLE_ENDIAN)
        table.putShort(0).putShort(1).putShort(sizes.size.toShort())
        var offset = table.capacity()
        for ((size, image) in sizes.zip(images)) {
            // One byte for each side, where 0 means 256.
            table.put(size.toByte()).put(size.toByte()).putShort(0)
            table.putShort(1).putShort(32).putInt(image.size).putInt(offset)
            offset += image.size
        }
        return ByteArrayOutputStream().apply {
            write(table.array())
            images.forEach(::write)
        }.toByteArray()
    }
}

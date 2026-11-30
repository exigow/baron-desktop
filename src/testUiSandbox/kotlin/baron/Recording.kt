package baron

import androidx.compose.ui.geometry.Offset
import java.awt.Color
import java.awt.Graphics2D
import java.awt.Polygon
import java.awt.RenderingHints
import java.awt.image.BufferedImage
import java.awt.image.DataBufferByte
import java.io.File
import java.io.IOException
import kotlin.math.roundToInt

class Recording(
    private val file: File
) : AutoCloseable {
    private var ffmpeg: Process? = null
    private var frame: BufferedImage? = null

    fun add(image: BufferedImage, pointer: Offset, pressed: Boolean, hold: Int) {
        val frame = frame ?: BufferedImage(even(image.width), even(image.height), BufferedImage.TYPE_3BYTE_BGR)
            .also { frame = it }
        val graphics = frame.createGraphics()
        graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
        graphics.color = Color.BLACK
        graphics.fillRect(0, 0, frame.width, frame.height)
        graphics.drawImage(image, 0, 0, null)
        drawPointer(graphics, pointer, pressed)
        graphics.dispose()
        val bytes = (frame.raster.dataBuffer as DataBufferByte).data
        val output = (ffmpeg ?: start(frame).also { ffmpeg = it }).outputStream
        repeat(hold) { output.write(bytes) }
    }

    override fun close() {
        val process = ffmpeg ?: return
        process.outputStream.close()
        check(process.waitFor() == 0) { "ffmpeg failed to write $file" }
    }

    private fun start(frame: BufferedImage): Process =
        try {
            ProcessBuilder(
                "ffmpeg", "-y", "-loglevel", "error",
                "-f", "rawvideo", "-pix_fmt", "bgr24", "-s", "${frame.width}x${frame.height}",
                "-r", "$FRAMES_PER_SECOND", "-i", "-",
                "-pix_fmt", "yuv420p", "-preset", "veryfast", "-movflags", "+faststart", file.path
            ).redirectOutput(ProcessBuilder.Redirect.DISCARD)
                .redirectError(ProcessBuilder.Redirect.INHERIT)
                .start()
        } catch (e: IOException) {
            throw IllegalStateException("ffmpeg is needed to record the UI tests. Install it and add it to PATH.", e)
        }

    private fun drawPointer(graphics: Graphics2D, pointer: Offset, pressed: Boolean) {
        val x = pointer.x.roundToInt()
        val y = pointer.y.roundToInt()
        if (pressed) {
            graphics.color = PRESS_COLOR
            graphics.fillOval(x - PRESS_RADIUS, y - PRESS_RADIUS, PRESS_RADIUS * 2, PRESS_RADIUS * 2)
        }
        val arrow = Polygon(ARROW_X, ARROW_Y, ARROW_X.size)
        arrow.translate(x, y)
        graphics.color = Color.WHITE
        graphics.fillPolygon(arrow)
        graphics.color = Color.BLACK
        graphics.drawPolygon(arrow)
    }

    private fun even(size: Int): Int =
        size + size % 2

    companion object {
        const val FRAMES_PER_SECOND = 30
        private const val PRESS_RADIUS = 14
        private val PRESS_COLOR = Color(255, 200, 0, 150)
        private val ARROW_X = intArrayOf(0, 0, 4, 7, 10, 7, 12)
        private val ARROW_Y = intArrayOf(0, 17, 13, 20, 19, 12, 12)
    }
}

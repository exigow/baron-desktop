package baron

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import androidx.compose.ui.geometry.Offset
import java.io.File
import java.io.IOException
import java.nio.ByteBuffer

class Recording(
    private val file: File
) : AutoCloseable {
    private var ffmpeg: Process? = null
    private var frame: Bitmap? = null
    private var pixels: ByteBuffer? = null
    private val finger = Paint(Paint.ANTI_ALIAS_FLAG)
    private val outline = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = OUTLINE_WIDTH
        color = Color.WHITE
    }

    fun add(image: Bitmap, pointer: Offset, pressed: Boolean, hold: Int) {
        val frame = frame ?: Bitmap.createBitmap(even(image.width), even(image.height), Bitmap.Config.ARGB_8888)
            .also { frame = it }
        val canvas = Canvas(frame)
        canvas.drawColor(Color.BLACK)
        canvas.drawBitmap(image, 0f, 0f, null)
        finger.color = if (pressed) PRESS_COLOR else FINGER_COLOR
        val radius = if (pressed) PRESS_RADIUS else FINGER_RADIUS
        canvas.drawCircle(pointer.x, pointer.y, radius, finger)
        canvas.drawCircle(pointer.x, pointer.y, radius, outline)
        val pixels = pixels ?: ByteBuffer.allocate(frame.byteCount)
            .also { pixels = it }
        pixels.rewind()
        frame.copyPixelsToBuffer(pixels)
        val output = (ffmpeg ?: start(frame).also { ffmpeg = it }).outputStream
        repeat(hold) { output.write(pixels.array()) }
    }

    override fun close() {
        val process = ffmpeg ?: return
        process.outputStream.close()
        check(process.waitFor() == 0) { "ffmpeg failed to write $file" }
    }

    private fun start(frame: Bitmap): Process =
        try {
            ProcessBuilder(
                "ffmpeg", "-y", "-loglevel", "error",
                "-f", "rawvideo", "-pix_fmt", "bgra", "-s", "${frame.width}x${frame.height}",
                "-r", "$FRAMES_PER_SECOND", "-i", "-",
                "-pix_fmt", "yuv420p", "-preset", "veryfast", "-movflags", "+faststart", file.path
            ).redirectError(ProcessBuilder.Redirect.INHERIT)
                .start()
        } catch (e: IOException) {
            throw IllegalStateException("ffmpeg is needed to record the UI tests. Install it and add it to PATH.", e)
        }

    private fun even(size: Int): Int =
        size + size % 2

    companion object {
        const val FRAMES_PER_SECOND = 30
        private const val FINGER_RADIUS = 22f
        private const val PRESS_RADIUS = 30f
        private const val OUTLINE_WIDTH = 3f
        private val FINGER_COLOR = Color.argb(110, 120, 120, 120)
        private val PRESS_COLOR = Color.argb(170, 255, 200, 0)
    }
}

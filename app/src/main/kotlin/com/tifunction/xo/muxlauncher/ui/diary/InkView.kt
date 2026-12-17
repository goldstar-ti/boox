package com.tifunction.xo.muxlauncher.ui.diary

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.util.Log
import android.view.MotionEvent
import android.view.SurfaceHolder
import android.view.SurfaceView
import com.onyx.android.sdk.data.note.TouchPoint
import com.onyx.android.sdk.pen.RawInputCallback
import com.onyx.android.sdk.pen.TouchHelper
import com.onyx.android.sdk.pen.data.TouchPointList
import com.tifunction.xo.muxlauncher.ink.InkPage
import com.tifunction.xo.muxlauncher.ink.InkPoint
import com.tifunction.xo.muxlauncher.ink.InkStroke
import com.tifunction.xo.muxlauncher.ink.fitScale

/**
 * The page the pen writes on. It is an Android view, not a composable, because the Onyx pen
 * SDK needs a SurfaceView to attach to. DiaryScreen puts it on the screen with AndroidView.
 *
 * On a Boox tablet the SDK's TouchHelper does the writing: the tablet draws the line under
 * the pen itself ("raw drawing"), which is far quicker than an app can redraw an e-ink
 * screen, and hands this view the finished stroke. The view keeps the strokes in an
 * [InkPage], draws them into its own surface so they are still there when raw drawing is
 * switched off, and tells [onChange] so the page is saved.
 *
 * The SDK calls copy Onyx's pen demo (github.com/onyx-intl/OnyxAndroidDemo,
 * ScribbleTouchHelperDemoActivity and ScribblePenUpRefreshDemoActivity). If TouchHelper
 * cannot be opened (another device, or a firmware change), the view falls back to Android's
 * ordinary stylus events and draws the line itself. That is slower, but the page still works.
 */
@SuppressLint("ViewConstructor")
class InkView(
    context: Context,
    private val inkColour: Int,
    private val paperColour: Int,
    private val penWidth: Float,
    private val eraserWidth: Float,
) : SurfaceView(context), SurfaceHolder.Callback {

    /** Called with the page after each stroke written or rubbed out. */
    var onChange: (InkPage) -> Unit = {}

    private var page: InkPage? = null

    // The page as a picture the size of the view. A new stroke is drawn onto it, and the
    // whole picture is copied to the surface, so earlier strokes are not drawn again each time.
    private var picture: Bitmap? = null

    private var helper: TouchHelper? = null

    // The stroke being written when the view is drawing for itself, in view pixels.
    private var live: MutableList<InkPoint>? = null

    private val paint = Paint().apply {
        isAntiAlias = true
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        color = inkColour
    }

    init {
        holder.addCallback(this)
    }

    /** Shows [next] in place of the page on screen. Null is a page with nothing written. */
    fun show(next: InkPage?) {
        if (next === page) return
        page = next
        repaint()
        // Another page can cover a different part of the view and be drawn at another scale.
        helper?.let { open ->
            penCall {
                open.setStrokeWidth(penWidth * scale())
                open.setLimitRect(pageRect(), ArrayList<Rect>())
            }
        }
        refreshPen()
    }

    // A page written in the other orientation is larger than the view one way, so it is drawn smaller.
    private fun scale(): Float = page?.let { fitScale(it.width, it.height, width, height) } ?: 1f

    // The part of the view the page covers, which is where the pen may write.
    private fun pageRect(): Rect {
        val held = page ?: return Rect(0, 0, width, height)
        val scale = scale()
        return Rect(0, 0, (held.width * scale).toInt(), (held.height * scale).toInt())
    }

    // ---------------------------------------------------------------- the surface

    override fun surfaceCreated(holder: SurfaceHolder) {}

    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
        repaint()
        openPen()
    }

    override fun surfaceDestroyed(holder: SurfaceHolder) {
        closePen()
        picture?.recycle()
        picture = null
    }

    /** Draws every stroke again into a new picture and shows it. */
    private fun repaint() {
        if (width == 0 || height == 0) return
        picture?.recycle()
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        bitmap.eraseColor(paperColour)
        picture = bitmap
        val scale = scale()
        val canvas = Canvas(bitmap)
        page?.strokes?.forEach { drawStroke(canvas, it.points, scale) }
        showPicture()
    }

    /** Copies the picture to the surface. */
    private fun showPicture() {
        val bitmap = picture ?: return
        val canvas = holder.lockCanvas() ?: return
        canvas.drawBitmap(bitmap, 0f, 0f, null)
        holder.unlockCanvasAndPost(canvas)
    }

    // A stroke is drawn as one smooth line of even width through its points, the same way
    // the demo draws its pencil. [scale] turns page pixels into view pixels.
    private fun drawStroke(canvas: Canvas, points: List<InkPoint>, scale: Float) {
        if (points.isEmpty()) return
        paint.strokeWidth = penWidth * scale
        val path = Path()
        var previousX = points[0].x * scale
        var previousY = points[0].y * scale
        path.moveTo(previousX, previousY)
        for (point in points) {
            val x = point.x * scale
            val y = point.y * scale
            path.quadTo(previousX, previousY, x, y)
            previousX = x
            previousY = y
        }
        // A tap leaves one point. A line to itself, with round ends, draws it as a dot.
        if (points.size == 1) path.lineTo(previousX, previousY)
        canvas.drawPath(path, paint)
    }

    // ---------------------------------------------------------------- strokes

    /** Adds a stroke whose points are in view pixels, as the pen gave them. */
    private fun addStroke(points: List<InkPoint>) {
        if (points.isEmpty() || width == 0 || height == 0) return
        // The first stroke fixes the page at the size the view has now.
        val held = page ?: InkPage(width, height, emptyList())
        page = held
        val scale = scale()
        val stroke = InkStroke(points.map { InkPoint(it.x / scale, it.y / scale, it.pressure) })
        val next = held.plus(stroke)
        page = next
        picture?.let { drawStroke(Canvas(it), stroke.points, scale) }
        showPicture()
        onChange(next)
    }

    /** Takes off the strokes that the eraser, at [points] in view pixels, passed over. */
    private fun rub(points: List<InkPoint>) {
        val held = page ?: return
        val scale = scale()
        val next = held.erased(points.map { InkPoint(it.x / scale, it.y / scale, it.pressure) }, eraserWidth / 2 / scale)
        if (next.strokes.size == held.strokes.size) return
        page = next
        repaint()
        refreshPen()
        onChange(next)
    }

    // ---------------------------------------------------------------- the Onyx pen

    private fun openPen() {
        closePen()
        if (width == 0 || height == 0) return
        helper = try {
            val made = TouchHelper.create(this, callback)
            // The order the demo uses: width, limit, open, then style. The pencil style is a
            // line of even width, which is what drawStroke draws, so the line the tablet
            // draws under the pen and the line this view draws afterwards match.
            made.setStrokeWidth(penWidth * scale())
                .setLimitRect(pageRect(), ArrayList<Rect>())
                .openRawDrawing()
            made.setStrokeStyle(TouchHelper.STROKE_STYLE_PENCIL)
            // Raw drawing is on only while this window is the one in front.
            made.setRawDrawingEnabled(hasWindowFocus())
            made
        } catch (e: Exception) {
            Log.w(TAG, "The Onyx pen could not be opened; drawing with ordinary stylus events", e)
            null
        } catch (e: LinkageError) {
            // A class or native library the SDK expects is missing on this device.
            Log.w(TAG, "The Onyx pen could not be opened; drawing with ordinary stylus events", e)
            null
        }
    }

    private fun closePen() {
        val open = helper ?: return
        helper = null
        penCall { open.closeRawDrawing() }
    }

    /**
     * While raw drawing is on, the tablet does not redraw this part of the screen. After the
     * view changes its own picture (undo, clear, another day), raw drawing is switched off
     * and on again so the change shows. The demo does the same, under "refresh ui".
     */
    private fun refreshPen() {
        val open = helper ?: return
        penCall {
            open.setRawDrawingEnabled(false)
            open.setRawDrawingEnabled(hasWindowFocus())
        }
    }

    // The demo switches raw drawing off in onPause and when the notification panel opens, and
    // on again afterwards. Losing and gaining window focus covers both, and a keyboard too.
    override fun onWindowFocusChanged(hasWindowFocus: Boolean) {
        super.onWindowFocusChanged(hasWindowFocus)
        val open = helper ?: return
        penCall { open.setRawDrawingEnabled(hasWindowFocus) }
        if (hasWindowFocus) showPicture()
    }

    private fun penCall(call: () -> Unit) {
        try {
            call()
        } catch (e: Exception) {
            Log.w(TAG, "An Onyx pen call failed", e)
        } catch (e: LinkageError) {
            Log.w(TAG, "An Onyx pen call failed", e)
        }
    }

    // The SDK hands over a whole stroke when the pen lifts. It may call from its own thread,
    // so the stroke is passed to the main thread, where the page and the surface are changed.
    private val callback = object : RawInputCallback() {
        override fun onBeginRawDrawing(b: Boolean, point: TouchPoint) {}
        override fun onEndRawDrawing(b: Boolean, point: TouchPoint) {}
        override fun onRawDrawingTouchPointMoveReceived(point: TouchPoint) {}

        override fun onRawDrawingTouchPointListReceived(list: TouchPointList) {
            val points = list.points.map { InkPoint(it.x, it.y, it.pressure) }
            post { addStroke(points) }
        }

        // The eraser end of a pen that has one.
        override fun onBeginRawErasing(b: Boolean, point: TouchPoint) {}
        override fun onEndRawErasing(b: Boolean, point: TouchPoint) {}
        override fun onRawErasingTouchPointMoveReceived(point: TouchPoint) {}

        override fun onRawErasingTouchPointListReceived(list: TouchPointList) {
            val points = list.points.map { InkPoint(it.x, it.y, it.pressure) }
            post { rub(points) }
        }
    }

    // ---------------------------------------------------------------- without the Onyx pen

    /**
     * With TouchHelper open the tablet handles the pen, and this only stops the touch going
     * to whatever is behind the page. Without it, a stylus writes and its eraser end rubs
     * out, from Android's ordinary events. A finger does neither, so a resting hand leaves no mark.
     */
    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (helper != null) return true
        val tool = event.getToolType(0)
        if (tool != MotionEvent.TOOL_TYPE_STYLUS && tool != MotionEvent.TOOL_TYPE_ERASER) return false
        val point = InkPoint(event.x, event.y, event.pressure)
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> live = mutableListOf(point)
            MotionEvent.ACTION_MOVE -> {
                val points = live ?: return true
                val last = points.last()
                points.add(point)
                if (tool == MotionEvent.TOOL_TYPE_STYLUS) {
                    // Show the newest piece of the line now; the whole stroke is kept when the pen lifts.
                    picture?.let { drawStroke(Canvas(it), listOf(last, point), 1f) }
                    showPicture()
                }
            }
            MotionEvent.ACTION_UP -> {
                val points = live ?: return true
                live = null
                if (tool == MotionEvent.TOOL_TYPE_ERASER) {
                    rub(points)
                } else {
                    addStroke(points)
                    // The pieces drawn while writing were at full size; draw the page as kept.
                    repaint()
                }
            }
            MotionEvent.ACTION_CANCEL -> {
                live = null
                repaint()
            }
        }
        return true
    }

    private companion object {
        const val TAG = "InkView"
    }
}

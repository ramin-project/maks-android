package ir.ramin.maks.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.util.AttributeSet
import android.util.TypedValue
import android.view.View
import androidx.core.content.ContextCompat
import ir.ramin.maks.R
import kotlin.math.min

/** Circular countdown: amber arc on a dark track with Persian digits in the middle. */
class CountdownView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val dm = resources.displayMetrics
    private fun dp(v: Float) = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, dm)
    private fun sp(v: Float) = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, v, dm)

    private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = dp(10f)
        color = ContextCompat.getColor(context, R.color.maks_track)
    }
    private val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = dp(10f)
        strokeCap = Paint.Cap.ROUND
        color = ContextCompat.getColor(context, R.color.maks_amber)
    }
    private val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.maks_text)
        textAlign = Paint.Align.CENTER
        textSize = sp(56f)
        typeface = Typeface.DEFAULT_BOLD
    }
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.maks_muted)
        textAlign = Paint.Align.CENTER
        textSize = sp(14f)
    }
    private val rect = RectF()
    private var progress = 1f
    private var value = ""
    var label: String = "ثانیه"
        set(v) { field = v; invalidate() }

    fun setProgress(fraction: Float, text: String) {
        progress = fraction.coerceIn(0f, 1f)
        value = text
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val size = min(width, height).toFloat()
        val pad = arcPaint.strokeWidth / 2f + dp(2f)
        val left = (width - size) / 2f + pad
        val top = (height - size) / 2f + pad
        rect.set(left, top, left + size - 2 * pad, top + size - 2 * pad)
        canvas.drawOval(rect, trackPaint)
        if (progress > 0f) canvas.drawArc(rect, -90f, -360f * progress, false, arcPaint)
        val cx = width / 2f
        val cy = height / 2f
        val fm = valuePaint.fontMetrics
        canvas.drawText(value, cx, cy - (fm.ascent + fm.descent) / 2f - dp(8f), valuePaint)
        canvas.drawText(label, cx, cy + dp(38f), labelPaint)
    }
}

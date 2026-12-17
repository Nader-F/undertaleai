package com.undertale.ai

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import com.yoyogames.runner.RunnerJNILib
import kotlin.math.hypot
import kotlin.math.min

/**
 * Multi-touch virtual tablet controller (8-way D-Pad + Z/X/C buttons).
 * Dispatches real RunnerJNILib.KeyEvent calls so both gameplay and AI recording capture human input.
 */
class TabletGamepadOverlay @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private var dpadCenterX = 0f
    private var dpadCenterY = 0f
    private var dpadRadius = 110f

    private var btnZ = RectF()
    private var btnX = RectF()
    private var btnC = RectF()

    private var humanMask = 0
    private var aiMask = 0
    private var controlsVisible = true

    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(72, 20, 24, 38)
        style = Paint.Style.FILL
    }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(150, 255, 255, 255)
        style = Paint.Style.STROKE
        strokeWidth = 3f
    }
    private val activeHumanPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(165, 255, 210, 64)
        style = Paint.Style.FILL
    }
    private val activeAiPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(155, 56, 224, 196)
        style = Paint.Style.FILL
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
    }

    fun setControlsVisible(visible: Boolean) {
        controlsVisible = visible
        invalidate()
    }

    fun isControlsVisible(): Boolean = controlsVisible

    fun setAiMask(mask: Int) {
        if (aiMask != mask) {
            aiMask = mask
            if (controlsVisible) postInvalidateOnAnimation()
        }
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        val unit = min(w, h).toFloat()
        dpadRadius = (unit * 0.16f).coerceIn(85f, 175f)
        dpadCenterX = dpadRadius + unit * 0.055f
        dpadCenterY = h - dpadRadius - unit * 0.06f

        val btnSize = (unit * 0.115f).coerceIn(66f, 128f)
        val margin = unit * 0.055f
        val rightEdge = w - margin
        val bottomEdge = h - margin

        btnZ.set(rightEdge - btnSize, bottomEdge - btnSize * 1.45f, rightEdge, bottomEdge - btnSize * 0.45f)
        btnX.set(rightEdge - btnSize * 2.25f, bottomEdge - btnSize, rightEdge - btnSize * 1.25f, bottomEdge)
        btnC.set(rightEdge - btnSize * 2.15f, bottomEdge - btnSize * 2.35f, rightEdge - btnSize * 1.15f, bottomEdge - btnSize * 1.35f)

        textPaint.textSize = btnSize * 0.42f
    }

    override fun onDraw(canvas: Canvas) {
        if (!controlsVisible) return
        val combined = humanMask or aiMask

        // D-Pad outer ring
        canvas.drawCircle(dpadCenterX, dpadCenterY, dpadRadius, bgPaint)
        canvas.drawCircle(dpadCenterX, dpadCenterY, dpadRadius, strokePaint)

        // D-Pad directional pads
        val pad = dpadRadius * 0.34f
        val dist = dpadRadius * 0.56f
        drawDirIndicator(canvas, dpadCenterX, dpadCenterY - dist, pad, 0, "▲")
        drawDirIndicator(canvas, dpadCenterX, dpadCenterY + dist, pad, 1, "▼")
        drawDirIndicator(canvas, dpadCenterX - dist, dpadCenterY, pad, 2, "◀")
        drawDirIndicator(canvas, dpadCenterX + dist, dpadCenterY, pad, 3, "▶")

        // Z / X / C buttons
        drawActionButton(canvas, btnZ, 4, "Z", combined)
        drawActionButton(canvas, btnX, 5, "X", combined)
        drawActionButton(canvas, btnC, 6, "C", combined)
    }

    private fun drawDirIndicator(canvas: Canvas, cx: Float, cy: Float, r: Float, bit: Int, glyph: String) {
        val flag = 1 shl bit
        if ((humanMask and flag) != 0) {
            canvas.drawCircle(cx, cy, r, activeHumanPaint)
        } else if ((aiMask and flag) != 0) {
            canvas.drawCircle(cx, cy, r, activeAiPaint)
        }
        val oldSz = textPaint.textSize
        textPaint.textSize = r * 0.9f
        val baseline = cy - (textPaint.descent() + textPaint.ascent()) / 2f
        canvas.drawText(glyph, cx, baseline, textPaint)
        textPaint.textSize = oldSz
    }

    private fun drawActionButton(canvas: Canvas, rect: RectF, bit: Int, label: String, combined: Int) {
        val cx = rect.centerX()
        val cy = rect.centerY()
        val r = rect.width() * 0.5f
        val flag = 1 shl bit
        val paint = when {
            (humanMask and flag) != 0 -> activeHumanPaint
            (aiMask and flag) != 0 -> activeAiPaint
            else -> bgPaint
        }
        canvas.drawCircle(cx, cy, r, paint)
        canvas.drawCircle(cx, cy, r, strokePaint)
        val baseline = cy - (textPaint.descent() + textPaint.ascent()) / 2f
        canvas.drawText(label, cx, baseline, textPaint)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (!controlsVisible) return false
        val action = event.actionMasked
        val actionIdx = event.actionIndex

        var newMask = 0
        var consumedAny = false

        for (i in 0 until event.pointerCount) {
            val isUp = (action == MotionEvent.ACTION_UP ||
                action == MotionEvent.ACTION_POINTER_UP ||
                action == MotionEvent.ACTION_CANCEL) && i == actionIdx
            if (isUp) continue

            val px = event.getX(i)
            val py = event.getY(i)

            val dx = px - dpadCenterX
            val dy = py - dpadCenterY
            val dist = hypot(dx, dy)
            if (dist <= dpadRadius * 1.45f) {
                consumedAny = true
                if (dist > dpadRadius * 0.16f) {
                    if (dy < -dpadRadius * 0.25f) newMask = newMask or (1 shl 0)
                    if (dy > dpadRadius * 0.25f) newMask = newMask or (1 shl 1)
                    if (dx < -dpadRadius * 0.25f) newMask = newMask or (1 shl 2)
                    if (dx > dpadRadius * 0.25f) newMask = newMask or (1 shl 3)
                }
                continue
            }

            if (isNearRect(btnZ, px, py)) { newMask = newMask or (1 shl 4); consumedAny = true }
            if (isNearRect(btnX, px, py)) { newMask = newMask or (1 shl 5); consumedAny = true }
            if (isNearRect(btnC, px, py)) { newMask = newMask or (1 shl 6); consumedAny = true }
        }

        applyHumanMask(newMask)
        return consumedAny || humanMask != 0
    }

    private fun isNearRect(r: RectF, x: Float, y: Float): Boolean {
        val pad = r.width() * 0.22f
        return x >= r.left - pad && x <= r.right + pad && y >= r.top - pad && y <= r.bottom + pad
    }

    private fun applyHumanMask(newMask: Int) {
        val changed = newMask xor humanMask
        if (changed == 0) return

        val androidKeys = intArrayOf(
            KeyEvent.KEYCODE_DPAD_UP,
            KeyEvent.KEYCODE_DPAD_DOWN,
            KeyEvent.KEYCODE_DPAD_LEFT,
            KeyEvent.KEYCODE_DPAD_RIGHT,
            KeyEvent.KEYCODE_Z,
            KeyEvent.KEYCODE_X,
            KeyEvent.KEYCODE_C
        )

        for (bit in 0 until 7) {
            val flag = 1 shl bit
            if ((changed and flag) != 0) {
                val isDown = (newMask and flag) != 0
                RunnerJNILib.KeyEvent(if (isDown) 0 else 1, androidKeys[bit])
            }
        }
        humanMask = newMask
        invalidate()
    }
}

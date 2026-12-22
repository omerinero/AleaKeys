package io.github.omerinero.aleakeys

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.content.Context
import android.content.res.Configuration
import android.graphics.Canvas
import android.graphics.Paint
import android.view.View
import android.view.animation.LinearInterpolator
import io.github.omerinero.aleakeys.internal.ui.PinIndicatorAppearance
import kotlin.math.roundToInt

/**
 * One dot for each character of an input, filled when the character is entered.
 *
 * It is not connected to the keyboard: set [length] when [AleaEvent.InputChanged] arrives. It never
 * receives the characters.
 *
 * @property capacity The number of dots. It must be positive.
 * @param theme The dots have the color of the key labels. The rest of the theme is not used.
 */
@SuppressLint("ViewConstructor")
public class AleaPinIndicatorView(
    context: Context,
    public val capacity: Int,
    private val theme: AleaTheme = AleaTheme(),
) : View(context) {
    /** The number of filled dots. Values out of range become 0 or [capacity]. */
    public var length: Int = 0
        set(value) {
            field = value.coerceIn(0, capacity)
            update()
        }

    /**
     * Whether the input was rejected. The dots become red, and shake once unless the system disables
     * animations. It stays until the app sets it to false.
     */
    public var isError: Boolean = false
        set(value) {
            val isNew = value && !field
            field = value
            update()
            if (isNew) startShake() else if (!value) stopShake()
        }

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var shakeOffset = 0f
    private val shake = ValueAnimator.ofFloat(*PinIndicatorAppearance.shakeOffsets.toFloatArray()).apply {
        duration = PinIndicatorAppearance.SHAKE_DURATION.toLong()
        interpolator = LinearInterpolator()
        addUpdateListener { moveTo(it.animatedValue as Float) }
    }

    init {
        require(capacity > 0) { "The capacity must be positive" }
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_YES
        update()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = dp(PinIndicatorAppearance.width(capacity)).roundToInt() + paddingLeft + paddingRight
        val height = dp(PinIndicatorAppearance.DOT_SIZE).roundToInt() + paddingTop + paddingBottom
        setMeasuredDimension(resolveSize(width, widthMeasureSpec), resolveSize(height, heightMeasureSpec))
    }

    override fun onDraw(canvas: Canvas) {
        val isNight = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        paint.color = PinIndicatorAppearance.dotColor(theme, isError, isNight)
        paint.strokeWidth = dp(PinIndicatorAppearance.OUTLINE_WIDTH)
        val radius = dp(PinIndicatorAppearance.DOT_SIZE) / 2
        val step = dp(PinIndicatorAppearance.DOT_SIZE + PinIndicatorAppearance.DOT_GAP)
        // Centered, in case that the app gives it more space.
        val firstX = paddingLeft + (width - paddingLeft - paddingRight - step * (capacity - 1)) / 2
        val y = paddingTop + (height - paddingTop - paddingBottom) / 2f
        for (index in 0 until capacity) {
            val isFilled = index < length
            val position = if (layoutDirection == LAYOUT_DIRECTION_RTL) capacity - 1 - index else index
            paint.style = if (isFilled) Paint.Style.FILL else Paint.Style.STROKE
            canvas.drawCircle(firstX + step * position, y, if (isFilled) radius else radius - paint.strokeWidth / 2, paint)
        }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        update()
    }

    override fun onDetachedFromWindow() {
        stopShake()
        super.onDetachedFromWindow()
    }

    private fun update() {
        contentDescription = PinIndicatorAppearance.accessibilityLabel(resources, length, capacity, isError)
        invalidate()
    }

    private fun startShake() {
        if (isAttachedToWindow && ValueAnimator.areAnimatorsEnabled()) shake.start()
    }

    private fun stopShake() {
        if (shake.isStarted) shake.cancel()
        moveTo(0f)
    }

    /** Keeps the translation that the app may have set. */
    private fun moveTo(offset: Float) {
        translationX += dp(offset - shakeOffset)
        shakeOffset = offset
    }

    private fun dp(value: Float) = value * resources.displayMetrics.density
}

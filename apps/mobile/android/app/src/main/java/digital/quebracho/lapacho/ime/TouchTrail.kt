package digital.quebracho.lapacho.ime

import android.animation.ValueAnimator
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.drawable.Drawable
import android.view.ViewGroup
import android.view.animation.LinearInterpolator
import kotlin.math.ceil
import kotlin.math.roundToInt

/**
 * Where the finger pressed, shown as it lifts: a drop, strongest at the exact
 * point and falling off around it, that fades out in [FADE_MS]. The key lit
 * under a finger does not say how near its edge the tap was; this does.
 *
 * Drawn over [host] in its overlay, so no key is laid out or drawn again for
 * it, and each drop only asks for its own square to be redrawn. A point lives
 * as long as its drop and is written nowhere.
 */
class TouchTrail(host: ViewGroup, color: Int, private val radius: Float) {
    // As many as fast typing has on screen at once; then the oldest moves.
    private val drops = List(DROPS) { Drop(color).also(host.overlay::add) }
    private var next = 0

    /** A drop at [x], [y] of the host. */
    fun show(x: Float, y: Float) {
        drops[next].fall(x, y)
        next = (next + 1) % drops.size
    }

    private inner class Drop(color: Int) : Drawable() {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            val rgb = color and 0xFFFFFF
            shader = RadialGradient(
                0f, 0f, radius,
                intArrayOf(rgb or (0xFF shl 24), rgb or (0x80 shl 24), rgb),
                floatArrayOf(0f, 0.35f, 1f),
                Shader.TileMode.CLAMP,
            )
            alpha = 0
        }
        private var x = 0f
        private var y = 0f
        private val fade = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = FADE_MS
            interpolator = LinearInterpolator()
            addUpdateListener {
                paint.alpha = (255 * strength(it.animatedFraction)).roundToInt()
                invalidateSelf()
            }
        }

        fun fall(x: Float, y: Float) {
            this.x = x
            this.y = y
            val r = ceil(radius).toInt()
            // Also redraws the square it leaves.
            setBounds(x.toInt() - r, y.toInt() - r, x.toInt() + r + 1, y.toInt() + r + 1)
            fade.start()
        }

        override fun draw(canvas: Canvas) {
            if (paint.alpha == 0) return
            canvas.save()
            canvas.translate(x, y)
            canvas.drawCircle(0f, 0f, radius, paint)
            canvas.restore()
        }

        override fun setAlpha(alpha: Int) {}
        override fun setColorFilter(filter: ColorFilter?) {}
        @Deprecated("Deprecated in Java")
        override fun getOpacity() = PixelFormat.TRANSLUCENT
    }

    companion object {
        const val FADE_MS = 250L
        /** About a key across: wide enough to see beside the finger that is leaving. */
        const val RADIUS_DP = 24f
        private const val DROPS = 4

        /**
         * Never in a private field, whatever the switch says: the drops would
         * spell a password to whoever looks on. Nor on a phone told to skip
         * [animations].
         */
        fun shows(on: Boolean, privateField: Boolean, animations: Boolean): Boolean = on && !privateField && animations

        /** How strong the drop is at [t], 0 to 1 of its life: slow to go at first, while the finger is still in the way. */
        fun strength(t: Float): Float = 1 - t * t
    }
}

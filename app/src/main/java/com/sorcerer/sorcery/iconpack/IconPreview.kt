package com.sorcerer.sorcery.iconpack

import android.animation.ValueAnimator
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Rect
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.Window
import android.view.WindowManager
import android.view.animation.AnimationUtils
import androidx.activity.addCallback
import androidx.appcompat.app.AppCompatDialog
import androidx.core.animation.doOnEnd
import androidx.core.graphics.drawable.toDrawable
import androidx.core.view.doOnPreDraw
import androidx.core.view.updateLayoutParams
import com.sorcerer.sorcery.iconpack.databinding.DialogIconPreviewBinding
import com.sorcerer.sorcery.iconpack.databinding.IconCellBinding

/** A transparent window lets the icon and its visible label travel outside the preview panel. */
internal class IconPreview(activity: MainActivity, icon: Icon, private val source: IconCellBinding) :
    AppCompatDialog(activity) {
    private val ui = DialogIconPreviewBinding.inflate(layoutInflater)
    private val original = source.image.drawable
    private var animator: ValueAnimator? = null
    private var closing = false

    init {
        supportRequestWindowFeature(Window.FEATURE_NO_TITLE)
        setContentView(ui.root)
        window!!.apply {
            setBackgroundDrawable(Color.TRANSPARENT.toDrawable())
            clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            setWindowAnimations(0)
            setLayout(MATCH_PARENT, MATCH_PARENT)
        }
        ui.name.text = icon.name
        ui.image.setImageResource(icon.resource)
        val packages = icon.components.map { it.substringBefore('/') }.distinct()
        ui.details.text = listOf(icon.id, packages.joinToString("\n")
            .ifEmpty { context.getString(R.string.alternate) }).joinToString("\n")
        ui.root.background = Color.BLACK.toDrawable()
        ui.close.setOnClickListener { close() }
        ui.root.setOnClickListener { close() }
        onBackPressedDispatcher.addCallback { close() }
        val density = context.resources.displayMetrics.density
        ui.root.addOnLayoutChangeListener { view, _, _, _, _, _, _, _, _ ->
            val width = minOf((360 * density).toInt(), view.width - view.paddingLeft - view.paddingRight)
            if (ui.panel.width > width) ui.panel.updateLayoutParams { this.width = width }
        }
        ui.root.doOnPreDraw {
            if (!closing) animatePreview()
        }
    }

    private fun animatePreview() {
        val visible = Rect()
        val canShare = source.image.drawable === original && source.image.getGlobalVisibleRect(visible) &&
            ui.image.getGlobalVisibleRect(visible) && visible.height() == ui.image.height
        val image = if (canShare) sharedElement(source.image, ui.image, source.image.width.toFloat() / ui.image.width)
            else null
        val label = if (canShare && source.label.isShown && source.label.getGlobalVisibleRect(visible) &&
            ui.name.getGlobalVisibleRect(visible) && visible.height() == ui.name.height) {
            sharedElement(source.label, ui.name, source.label.textSize / ui.name.textSize, crossfade = true)
        } else null

        val motion = ValueAnimator.ofFloat(0f, 1f)
        animator = motion
        motion.duration = if (closing) 220 else 300
        val easing = AnimationUtils.loadInterpolator(context, android.R.interpolator.fast_out_slow_in)
        motion.interpolator = null
        motion.addUpdateListener {
            val time = it.animatedFraction
            val progress = easing.getInterpolation(time)
            ui.root.background.alpha = (112 * progress).toInt()
            ui.panel.background.alpha = (255 * progress).toInt()
            if (image == null) ui.image.alpha = progress

            // Fade stationary text in over the second half of the same reversible timeline.
            val textAlpha = (2f * time - 1f).coerceIn(0f, 1f)
            ui.details.alpha = textAlpha
            ui.close.alpha = textAlpha
            if (label == null) ui.name.alpha = textAlpha

            image?.invoke(progress)
            label?.invoke(progress)
        }
        motion.doOnEnd {
            animator = null
            ui.root.overlay.clear()
            ui.image.alpha = 1f
            ui.name.alpha = 1f
            if (closing) dismiss()
        }
        if (closing) motion.reverse() else motion.start()
    }

    // Measure both windows again on exit, as the keyboard or scroll position may have changed.
    private fun sharedElement(source: View, target: View, startScale: Float, crossfade: Boolean = false): (Float) -> Unit {
        val from = IntArray(2)
        val to = IntArray(2)
        val origin = IntArray(2)
        source.getLocationOnScreen(from)
        target.getLocationOnScreen(to)
        ui.root.getLocationOnScreen(origin)
        val dx = from[0] - to[0] + (source.width - target.width) / 2f
        val dy = from[1] - to[1] + (source.height - target.height) / 2f
        val left = to[0] - origin[0]
        val top = to[1] - origin[1]

        // Draw the laid-out views outside the scroll container without reflowing text each frame.
        fun overlay(content: View) = object : View(context) {
            override fun onDraw(canvas: Canvas) = content.draw(canvas)
        }.apply {
            val x = left + (target.width - content.width) / 2
            val y = top + (target.height - content.height) / 2
            layout(x, y, x + content.width, y + content.height)
            ui.root.overlay.add(this)
        }

        val end = overlay(target)
        // A grid label may be ellipsized while the dialog title wraps onto several lines.
        val start = if (crossfade) overlay(source) else null
        source.alpha = 0f
        target.alpha = 0f
        return { progress ->
            val distance = 1f - progress
            end.translationX = dx * distance
            end.translationY = dy * distance
            end.scaleX = 1f + (startScale - 1f) * distance
            end.scaleY = end.scaleX
            if (start != null) {
                start.translationX = end.translationX
                start.translationY = end.translationY
                start.scaleX = end.scaleX / startScale
                start.scaleY = start.scaleX
                end.alpha = ((progress - 0.2f) / 0.4f).coerceIn(0f, 1f)
                start.alpha = 1f - end.alpha
            }
        }
    }

    private fun close() {
        if (closing) return
        closing = true
        if (!ui.root.isLaidOut) dismiss() else animator?.reverse() ?: animatePreview()
    }

    override fun dismiss() {
        animator?.removeAllListeners()
        animator?.cancel()
        source.image.alpha = 1f
        source.label.alpha = 1f
        super.dismiss()
    }
}

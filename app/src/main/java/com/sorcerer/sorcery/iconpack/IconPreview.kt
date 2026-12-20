package com.sorcerer.sorcery.iconpack

import android.animation.ValueAnimator
import android.content.ComponentName
import android.content.pm.PackageManager
import android.content.res.Resources
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Rect
import android.graphics.drawable.Drawable
import android.graphics.drawable.TransitionDrawable
import android.os.Build
import android.provider.Settings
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
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import androidx.lifecycle.lifecycleScope
import com.sorcerer.sorcery.iconpack.databinding.DialogIconPreviewBinding
import com.sorcerer.sorcery.iconpack.databinding.IconCellBinding
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** A transparent window lets the icon and its visible label travel outside the preview panel. */
internal class IconPreview(
    activity: MainActivity,
    private val icon: Icon,
    private val source: IconCellBinding,
    private val entries: List<LaunchEntry>
) : AppCompatDialog(activity) {
    private val loader = EntryIconLoader(activity.lifecycleScope, ::loadOriginal, ::renderOriginal)
    private var index = 0
    private val ui = DialogIconPreviewBinding.inflate(layoutInflater)
    // The floating dialog stops at the system bars. Dim the edge-to-edge host behind it.
    private val host = activity.window.decorView
    private val scrim = Color.BLACK.toDrawable().apply { alpha = 0 }
    private val resizeScrim = View.OnLayoutChangeListener { view, _, _, _, _, _, _, _, _ ->
        scrim.setBounds(0, 0, view.width, view.height)
    }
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
        if (entries.isEmpty()) {
            val packages = icon.components.map { it.substringBefore('/') }.distinct()
            ui.details.text = listOf(icon.id, packages.joinToString("\n")
                .ifEmpty { context.getString(R.string.alternate) }).joinToString("\n")
        } else {
            setupComparison()
        }
        scrim.setBounds(0, 0, host.width, host.height)
        host.overlay.add(scrim)
        host.addOnLayoutChangeListener(resizeScrim)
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

    private fun setupComparison() {
        ui.appIcon.isVisible = true
        ui.arrow.isVisible = true
        ui.captions.isVisible = true
        ui.image.contentDescription = icon.name
        val maxSize = ui.appIcon.layoutParams.width
        ui.images.addOnLayoutChangeListener { row, _, _, _, _, _, _, _, _ ->
            val size = minOf(maxSize, (row.width - ui.arrow.width) / 2).coerceAtLeast(1)
            for (view in listOf(ui.appIcon, ui.image)) {
                if (view.layoutParams.width != size) view.updateLayoutParams {
                    width = size
                    height = size
                }
            }
            val captionWidth = size * 2 + ui.arrow.width
            if (ui.captions.layoutParams.width != captionWidth) {
                ui.captions.updateLayoutParams { width = captionWidth }
            }
        }
        ui.selector.isVisible = entries.size > 1
        ui.previous.setOnClickListener { showEntry((index + entries.size - 1) % entries.size) }
        ui.next.setOnClickListener { showEntry((index + 1) % entries.size) }
        showEntry(0)
    }

    private fun showEntry(position: Int) {
        if (closing) return
        index = position
        val entry = entries[index]
        val ambiguous = entries.any { it != entry && it.name == entry.name && it.pkg == entry.pkg }
        val detail = if (ambiguous) entry.component.replace('/', '\n') else entry.pkg
        ui.details.text = listOf(icon.id, detail).joinToString("\n")
        ui.entry.text = context.getString(R.string.entry_position, entry.name, index + 1, entries.size)
        ui.appIcon.contentDescription = entry.name
        loader.select(entry)
    }

    private suspend fun loadOriginal(entry: LaunchEntry): Drawable? = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        try {
            ComponentName.unflattenFromString(entry.component)?.let { component ->
                // PackageManager.getActivityIcon can return the active desktop icon pack on vivo.
                val activity = pm.getActivityInfo(component, 0)
                val id = activity.iconResource
                if (id == 0) null else pm.getResourcesForApplication(activity.applicationInfo)
                    .getDrawable(id, null)
            }
        } catch (_: PackageManager.NameNotFoundException) {
            null
        } catch (_: Resources.NotFoundException) {
            null
        } catch (_: SecurityException) {
            null
        }
    }

    private fun renderOriginal(loading: Boolean, drawable: Drawable?) {
        ui.appCaption.setText(originalCaption(loading, drawable != null))
        if (loading) {
            ui.appIcon.setImageDrawable(null)
            return
        }
        val next = drawable ?: context.packageManager.defaultActivityIcon
        if (ui.appIcon.isLaidOut && animationsEnabled()) {
            val transition = TransitionDrawable(arrayOf(Color.TRANSPARENT.toDrawable(), next))
            ui.appIcon.setImageDrawable(transition)
            transition.startTransition(150)
        } else {
            ui.appIcon.setImageDrawable(next)
        }
    }

    // TransitionDrawable does not follow the system animator setting on its own.
    private fun animationsEnabled() = if (Build.VERSION.SDK_INT >= 26) {
        ValueAnimator.areAnimatorsEnabled()
    } else {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f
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
            scrim.alpha = (112 * progress).toInt()
            ui.panel.background.alpha = (255 * progress).toInt()
            if (image == null) ui.image.alpha = progress

            // Fade stationary text in over the second half of the same reversible timeline.
            val textAlpha = (2f * time - 1f).coerceIn(0f, 1f)
            ui.appIcon.alpha = textAlpha
            ui.arrow.alpha = 0.65f * textAlpha
            ui.captions.alpha = textAlpha
            ui.selector.alpha = textAlpha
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
        loader.cancel()
        if (!ui.root.isLaidOut) dismiss() else animator?.reverse() ?: animatePreview()
    }

    override fun dismiss() {
        loader.cancel()
        animator?.removeAllListeners()
        animator?.cancel()
        host.removeOnLayoutChangeListener(resizeScrim)
        host.overlay.remove(scrim)
        source.image.alpha = 1f
        source.label.alpha = 1f
        super.dismiss()
    }
}

// A wrapping loading message would move the icon and title after their animation endpoints are measured.
internal fun originalCaption(loading: Boolean, hasIcon: Boolean): Int =
    if (loading || hasIcon) R.string.app_original else R.string.original_unavailable

/** Clear the previous result synchronously, even if the next lookup has to wait for IO. */
internal class EntryIconLoader<T>(
    private val scope: CoroutineScope,
    private val load: suspend (LaunchEntry) -> T?,
    private val render: (loading: Boolean, icon: T?) -> Unit
) {
    private var job: Job? = null

    fun select(entry: LaunchEntry) {
        cancel()
        render(true, null)
        job = scope.launch {
            val icon = load(entry)
            if (isActive) render(false, icon)
        }
    }

    fun cancel() {
        job?.cancel()
    }
}

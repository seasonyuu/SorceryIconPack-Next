package com.sorcerer.sorcery.iconpack

import android.animation.ValueAnimator
import android.graphics.Rect
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import androidx.core.animation.doOnEnd
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.core.view.isInvisible
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.recyclerview.widget.RecyclerView
import com.sorcerer.sorcery.iconpack.databinding.ActivityMainBinding

/** Animate a separate search surface, keeping the browsing grid and its scroll state intact. */
internal class SearchPanel(
    private val page: ActivityMainBinding,
    private val controller: WindowInsetsControllerCompat,
    private val onModeChanged: (Boolean) -> Unit,
    private val onProgress: (Float) -> Unit,
    private val onQuery: () -> Unit
) {
    private val panel = page.search
    private var animator: ValueAnimator? = null
    private var progress = 0f
    var active = false
        private set

    init {
        page.title.setOnClickListener { show(true) }
        panel.back.setOnClickListener { show(false) }
        panel.clear.setOnClickListener {
            panel.query.text.clear()
            focus()
        }
        panel.query.doAfterTextChanged {
            panel.clear.isInvisible = it.isNullOrEmpty()
            panel.graphic.isVisible = it.isNullOrBlank()
            onQuery()
        }
        panel.query.setOnEditorActionListener { _, action, event ->
            if (action != EditorInfo.IME_ACTION_SEARCH && event?.keyCode != KeyEvent.KEYCODE_ENTER) false else {
                controller.hide(WindowInsetsCompat.Type.ime())
                true
            }
        }
        panel.results.addOnItemTouchListener(object : RecyclerView.SimpleOnItemTouchListener() {
            override fun onInterceptTouchEvent(rv: RecyclerView, event: MotionEvent): Boolean {
                if (event.actionMasked == MotionEvent.ACTION_DOWN) {
                    controller.hide(WindowInsetsCompat.Type.ime())
                }
                return false
            }
        })
    }

    private fun focus() {
        panel.query.requestFocus()
        controller.show(WindowInsetsCompat.Type.ime())
    }

    fun show(open: Boolean, animate: Boolean = true) {
        if (open == active) return
        active = open
        animator?.cancel()
        onModeChanged(open)
        if (open) {
            panel.root.isVisible = true
            page.browse.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
        } else {
            panel.query.clearFocus()
            controller.hide(WindowInsetsCompat.Type.ime())
        }
        val target = if (open) 1f else 0f
        if (!animate) {
            render(target)
            return
        }
        animator = ValueAnimator.ofFloat(progress, target).apply {
            duration = if (open) 450 else 320
            addUpdateListener { render(it.animatedValue as Float) }
            doOnEnd {
                if (active != open) return@doOnEnd
                if (open) {
                    focus()
                } else {
                    panel.root.isVisible = false
                    panel.query.text.clear()
                    page.browse.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_AUTO
                }
            }
            start()
        }
    }

    private fun render(value: Float) {
        progress = value
        val expand = (value * 1.6f).coerceAtMost(1f)
        val remaining = 1f - expand
        // Slide the entire strip behind the header without drawing over the search card.
        with(page.tabStrip) {
            val offset = (height * expand).toInt()
            translationY = -offset.toFloat()
            clipBounds = if (offset == 0) null else Rect(0, offset, width, height)
        }
        page.pager.alpha = remaining
        page.searchCard.alpha = (1f - value * 4).coerceAtLeast(0f)
        panel.body.alpha = expand
        val reveal = ((value - 0.55f) / 0.45f).coerceIn(0f, 1f)
        panel.graphic.alpha = 0.1f * reveal
        panel.controls.alpha = reveal
        panel.bar.alpha = (value * 4).coerceAtMost(1f)
        val card = page.searchCard
        panel.bar.translationY = (page.appBar.top + card.top) * remaining
        panel.bar.clipBounds = if (remaining == 0f) null else Rect(
            (card.left * remaining).toInt(), 0,
            panel.bar.width - ((page.header.width - card.right) * remaining).toInt(),
            panel.bar.height - ((panel.bar.height - card.height) * remaining).toInt()
        )
        onProgress(expand)
    }
}

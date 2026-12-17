package com.sorcerer.sorcery.iconpack

import android.animation.ValueAnimator
import android.content.res.Configuration
import android.graphics.drawable.Animatable2
import android.graphics.drawable.AnimatedVectorDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.provider.Settings
import android.view.View
import android.view.ViewGroup
import androidx.activity.ComponentActivity
import androidx.annotation.RequiresApi
import androidx.core.view.WindowCompat
import androidx.core.view.doOnDetach
import androidx.core.view.doOnPreDraw
import com.sorcerer.sorcery.iconpack.databinding.TreeIntroBinding

internal fun ComponentActivity.showTreeIntro(content: View) {
    if (Build.VERSION.SDK_INT < 23) return
    if (Build.VERSION.SDK_INT >= 26 && !ValueAnimator.areAnimatorsEnabled()) return
    val scale = if (Build.VERSION.SDK_INT >= 33) {
        ValueAnimator.getDurationScale()
    } else {
        Settings.Global.getFloat(contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
    }
    if (scale <= 0f) return

    val host = findViewById<ViewGroup>(android.R.id.content)
    val intro = TreeIntroBinding.inflate(layoutInflater, host, false)
    val accessibility = content.importantForAccessibility
    content.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
    host.addView(intro.root)
    val bars = WindowCompat.getInsetsController(window, window.decorView)
    val lightStatus = bars.isAppearanceLightStatusBars
    val lightNavigation = bars.isAppearanceLightNavigationBars
    val nightMode = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
    val light = nightMode != Configuration.UI_MODE_NIGHT_YES
    bars.isAppearanceLightStatusBars = light
    bars.isAppearanceLightNavigationBars = light
    // The window entrance can obscure the first frames of the tree.
    // Keep the background opaque for that transition, then start our own timeline.
    val transition = resources.getInteger(android.R.integer.config_shortAnimTime)
    intro.root.doOnPreDraw {
        it.postDelayed({
            if (intro.root.isAttachedToWindow) intro.play {
                bars.isAppearanceLightStatusBars = lightStatus
                bars.isAppearanceLightNavigationBars = lightNavigation
                host.removeView(intro.root)
                content.importantForAccessibility = accessibility
            }
        }, (transition * scale).toLong())
    }
}

@RequiresApi(23)
private fun TreeIntroBinding.play(finished: () -> Unit) {
    val growth = root.context.getDrawable(R.drawable.tree_growth) as AnimatedVectorDrawable
    tree.setImageDrawable(growth)
    growth.registerAnimationCallback(object : Animatable2.AnimationCallback() {
        override fun onAnimationEnd(drawable: Drawable) {
            root.animate().alpha(0f).setDuration(120).withEndAction(finished).start()
        }
    })
    root.doOnDetach {
        growth.clearAnimationCallbacks()
        growth.stop()
        root.animate().cancel()
    }
    growth.start()
}

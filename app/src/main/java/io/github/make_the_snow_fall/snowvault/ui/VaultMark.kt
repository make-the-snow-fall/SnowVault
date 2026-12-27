package io.github.make_the_snow_fall.snowvault.ui

import android.animation.ValueAnimator
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import io.github.make_the_snow_fall.snowvault.R

// The launcher artwork occupies the central 54 units of a 108-unit adaptive icon.
@Composable
internal fun VaultMark(modifier: Modifier = Modifier) {
    val animate = !LocalInspectionMode.current && ValueAnimator.areAnimatorsEnabled()
    val clock = remember(animate) { Animatable(if (animate) 0f else 1f) }
    LaunchedEffect(clock) {
        if (animate) clock.animateTo(1f, tween(1080, easing = LinearEasing))
    }

    Box(modifier.graphicsLayer {
        val t = clock.value
        val settle = t.ease(0f, .58f)
        scaleX = .94f + .06f * settle
        scaleY = scaleX
        translationY = size.height * .035f * (1f - settle)
    }) {
        Image(
            painterResource(R.drawable.vault_case), null,
            Modifier.fillMaxSize().graphicsLayer(scaleX = 1.86f, scaleY = 1.86f)
        )
        Image(
            painterResource(R.drawable.vault_dial), null,
            Modifier.fillMaxSize().graphicsLayer {
                val t = clock.value
                scaleX = 1.86f
                scaleY = 1.86f
                rotationZ = -28f + 30f * t.ease(.06f, .70f) - 2f * t.ease(.70f, .94f)
            }
        )
        Image(
            painterResource(R.drawable.vault_snow), null,
            Modifier.fillMaxSize().graphicsLayer {
                val t = clock.value
                val turn = t.ease(.18f, 1f)
                rotationZ = 16f * (1f - turn)
                scaleX = 1.86f * (.91f + .09f * turn)
                scaleY = scaleX
                alpha = .65f + .35f * t.ease(.12f, .63f)
            }
        )
    }
}

private fun Float.ease(start: Float, end: Float): Float {
    val t = ((this - start) / (end - start)).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

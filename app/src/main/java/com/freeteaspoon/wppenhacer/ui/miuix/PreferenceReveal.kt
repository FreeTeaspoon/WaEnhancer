package com.freeteaspoon.wppenhacer.ui.miuix

import dev.hyperkit.motion.LocalHyperBlurEnabled
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.rememberTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.LayerOutsets
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.material.isRenderEffectSupported

private val RevealBlurRadius = 12.dp
private val RevealSpring = spring(
    dampingRatio = 0.9f,
    stiffness = 400f,
    visibilityThreshold = IntSize.VisibilityThreshold,
)

@Composable
internal fun PreferenceReveal(
    visible: Boolean,
    blur: Boolean = true,
    alignment: Alignment.Vertical = Alignment.Top,
    content: @Composable () -> Unit,
) {
    var mounted by remember { mutableStateOf(visible) }
    val transitionState = remember { MutableTransitionState(visible) }
    if (visible) mounted = true
    if (!mounted) return
    transitionState.targetState = visible
    val transition = rememberTransition(transitionState, label = "Preference reveal")
    val opacity = transition.animateFloat({ tween(180) }, label = "Opacity") { if (it) 1f else 0f }
    val blurEnabled = blur && LocalHyperBlurEnabled.current && isRenderEffectSupported()
    val clarity = if (blurEnabled) {
        transition.animateFloat(
            transitionSpec = { tween(if (targetState) 420 else 160, easing = FastOutSlowInEasing) },
            label = "Clarity",
        ) { if (it) 1f else 0f }
    } else null
    val moving by remember(opacity, clarity) {
        derivedStateOf { opacity.value < 1f || (clarity?.value ?: 1f) < 1f }
    }
    val layer = if (moving) Modifier.graphicsLayer {
        alpha = opacity.value
        val radius = RevealBlurRadius.toPx() * (1f - (clarity?.value ?: 1f))
        if (alpha > 0f && radius > 0.01f) {
            val halo = RevealBlurRadius * 3
            outsets = LayerOutsets(left = halo, top = halo, right = halo, bottom = halo)
            renderEffect = BlurEffect(radius, radius, TileMode.Decal)
        } else {
            outsets = LayerOutsets.Zero
            renderEffect = null
        }
    } else Modifier
    transition.AnimatedVisibility(
        visible = { it },
        enter = expandVertically(RevealSpring, expandFrom = alignment, clip = !blurEnabled),
        exit = shrinkVertically(RevealSpring, shrinkTowards = alignment, clip = !blurEnabled),
    ) {
        Column(modifier = layer) { content() }
    }
}

package com.freeteaspoon.wppenhacer.ui.miuix

import android.animation.ValueAnimator
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.utils.springAnimateToPage

/** Keeps selection pinned to the requested destination during cancellable pager retargeting. */
@Stable
internal class PrimaryPagerNavigationState(
    val pagerState: PagerState,
    private val scope: CoroutineScope,
    private val animationsEnabled: Boolean,
    private val rootTabBack: RootTabBackState,
) {
    var selectedPage by mutableIntStateOf(pagerState.currentPage)
        private set
    private var navigatingTo by mutableStateOf<Int?>(null)
    private var request = 0
    private var job: Job? = null

    fun navigateTo(page: Int) {
        if (page !in 0 until pagerState.pageCount) return
        if (page == selectedPage && page == pagerState.currentPage) return
        val currentRequest = ++request
        job?.cancel()
        selectedPage = page
        rootTabBack.targetPage.value = page
        navigatingTo = page
        job = scope.launch {
            try {
                if (animationsEnabled) {
                    pagerState.springAnimateToPage(page)
                } else {
                    pagerState.scrollToPage(page)
                }
            } finally {
                if (currentRequest == request) {
                    navigatingTo = null
                    selectedPage = pagerState.currentPage
                    rootTabBack.targetPage.value = selectedPage
                    job = null
                }
            }
        }
    }

    fun syncPage() {
        if (navigatingTo == null) {
            selectedPage = pagerState.currentPage
            rootTabBack.targetPage.value = selectedPage
        }
    }

    fun dispose() {
        request++
        job?.cancel()
        job = null
        navigatingTo = null
    }
}

@Composable
internal fun rememberPrimaryPagerNavigationState(
    pagerState: PagerState,
    animationsEnabled: Boolean,
    rootTabBack: RootTabBackState,
    scope: CoroutineScope = rememberCoroutineScope(),
): PrimaryPagerNavigationState = remember(pagerState, animationsEnabled, rootTabBack, scope) {
    PrimaryPagerNavigationState(pagerState, scope, animationsEnabled, rootTabBack)
}

/** Tracks Android's animator-duration setting so pager navigation snaps when animations are off. */
@Composable
internal fun rememberSystemAnimationsEnabled(): Boolean {
    val context = LocalContext.current
    var enabled by remember(context) { mutableStateOf(ValueAnimator.areAnimatorsEnabled()) }
    DisposableEffect(context) {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                enabled = ValueAnimator.areAnimatorsEnabled()
            }
        }
        val registered = runCatching {
            context.contentResolver.registerContentObserver(
                Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE),
                false,
                observer,
            )
        }.isSuccess
        onDispose {
            if (registered) runCatching { context.contentResolver.unregisterContentObserver(observer) }
        }
    }
    return enabled
}

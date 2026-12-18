@file:OptIn(top.yukonga.miuix.kmp.interfaces.ExperimentalScrollBarApi::class)

package com.freeteaspoon.wppenhacer.ui.miuix

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.freeteaspoon.wppenhacer.R
import top.yukonga.miuix.kmp.anim.folmeSpring
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.PullToRefresh
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.VerticalScrollBar
import top.yukonga.miuix.kmp.basic.rememberPullToRefreshState
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.ChevronBackward
import top.yukonga.miuix.kmp.material.isRenderEffectSupported
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.squircle.squircleSurface
import top.yukonga.miuix.kmp.symbol.rememberSymbolPainter
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

internal object ManagerTokens {
    val OuterMargin = 12.dp
    val CardCorner = 16.dp
    val PageItemBottomSpacing = 6.dp
    val MaxContentWidth = 880.dp
}

internal fun Modifier.managerPageItem(): Modifier = padding(
    start = ManagerTokens.OuterMargin,
    end = ManagerTokens.OuterMargin,
    bottom = ManagerTokens.PageItemBottomSpacing,
)

@Composable
internal fun rememberManagerBackdrop(): LayerBackdrop? {
    if (
        !LocalManagerBlurEnabled.current ||
        !isRenderEffectSupported() ||
        !isRuntimeShaderSupported()
    ) return null
    val surface = MiuixTheme.colorScheme.surface
    return rememberLayerBackdrop(backgroundColor = surface)
}

@Composable
internal fun ManagerGroupCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Card(
        modifier = modifier.managerPageItem().fillMaxWidth(),
        cornerRadius = ManagerTokens.CardCorner,
        insideMargin = PaddingValues(0.dp),
        pressFeedbackType = PressFeedbackType.None,
        content = { content() },
    )
}

internal fun LazyListScope.managerSection(title: String, key: String) {
    item(key = "section-$key", contentType = PageStart.Heading) {
        SmallTitle(text = title, modifier = Modifier.semantics { heading() })
    }
}

internal class ManagerCardItem(
    val key: String,
    val content: @Composable ColumnScope.() -> Unit,
)

internal fun LazyListScope.managerGroupedCardItems(
    keyPrefix: String,
    items: List<ManagerCardItem>,
    outerTopPadding: Dp = 0.dp,
    outerBottomPadding: Dp = 6.dp,
) {
    items(count = items.size, key = { "$keyPrefix:${items[it].key}" }, contentType = { "manager-group-row" }) { index ->
        val first = index == 0
        val last = index == items.lastIndex
        val topRadius = if (first) 16.dp else 0.dp
        val bottomRadius = if (last) 16.dp else 0.dp
        Column(
            Modifier
                .animateItem(
                    fadeInSpec = folmeSpring(damping = 0.9f, response = 0.3f),
                    placementSpec = folmeSpring(damping = 0.9f, response = 0.3f),
                    fadeOutSpec = folmeSpring(damping = 0.9f, response = 0.3f),
                )
                .padding(horizontal = 12.dp)
                .padding(top = if (first) outerTopPadding else 0.dp, bottom = if (last) outerBottomPadding else 0.dp)
                .fillMaxWidth()
                .squircleSurface(
                    color = MiuixTheme.colorScheme.surfaceContainer,
                    topStart = topRadius,
                    topEnd = topRadius,
                    bottomEnd = bottomRadius,
                    bottomStart = bottomRadius,
                ),
        ) {
            items[index].content(this)
        }
    }
}

@Composable
internal fun rememberManagerListScrollBehavior(listState: LazyListState): ScrollBehavior {
    val behavior = MiuixScrollBehavior()
    val blurFadeDistance = with(LocalDensity.current) { 48.dp.toPx() }
    LaunchedEffect(listState, behavior, blurFadeDistance) {
        var previous = emptyMap<Any, Int>()
        var initialized = false
        snapshotFlow { listState.layoutInfo to listState.isScrollInProgress }
            .collect { (layout, scrolling) ->
                if (layout.visibleItemsInfo.isEmpty()) return@collect
                val positions = layout.visibleItemsInfo.associate { it.key to it.offset }
                val common = positions.keys.firstOrNull { it in previous }
                val displacement = common?.let { positions.getValue(it) - previous.getValue(it) } ?: 0
                // Content-size changes do not send nested scroll. Preserve the collapsed bar.
                if (initialized && !scrolling && displacement != 0) {
                    behavior.state.contentOffset += displacement
                }
                val offset = if (listState.firstVisibleItemIndex == 0) {
                    listState.firstVisibleItemScrollOffset.toFloat()
                } else maxOf(blurFadeDistance, -behavior.state.heightOffsetLimit)
                // Restore/direct jumps also bypass nested scroll, including a jump to the top.
                if (!initialized || common == null || !scrolling) {
                    if (listState.canScrollBackward) {
                        behavior.state.contentOffset = minOf(behavior.state.contentOffset, -offset)
                        behavior.state.heightOffset = behavior.state.heightOffsetLimit
                    } else if (displacement == 0 || !initialized) {
                        behavior.state.contentOffset = 0f
                        behavior.state.heightOffset = 0f
                    }
                }
                initialized = true
                previous = positions
            }
    }
    return behavior
}

@Composable
internal fun ManagerDetailScaffold(
    title: String,
    wide: Boolean,
    onBack: (() -> Unit)?,
    modifier: Modifier = Modifier,
    contentMaxWidth: Dp? = ManagerTokens.MaxContentWidth,
    fullWidthSafeInsets: Boolean = false,
    listState: LazyListState = rememberLazyListState(),
    bottomPadding: Dp = 0.dp,
    isRefreshing: Boolean = false,
    refreshEnabled: Boolean = true,
    onRefresh: (() -> Unit)? = null,
    pageState: ManagerPageStateKind = ManagerPageStateKind.CONTENT,
    stateTitle: String = stringResource(if (pageState == ManagerPageStateKind.ERROR) R.string.manager_load_failed else R.string.manager_loading),
    stateMessage: String = "",
    stateActionText: String? = null,
    onStateAction: (() -> Unit)? = null,
    onRetry: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    fixedContent: (@Composable () -> Unit)? = null,
    scrollingControl: (@Composable () -> Unit)? = null,
    content: LazyListScope.() -> Unit,
) {
    val layoutDirection = LocalLayoutDirection.current
    val pageContent = MishkaPageContent(content)
    var controlHeight by remember { mutableIntStateOf(0) }
    var pullProgress by remember { mutableFloatStateOf(0f) }
    val behavior = rememberManagerListScrollBehavior(listState)
    val backdrop = rememberManagerBackdrop()
    val scrollBarAdapter = rememberMeasuredScrollBarAdapter(listState)
    val suppressRefresh = !refreshEnabled ||
        pageState == ManagerPageStateKind.LOADING ||
        (pageState == ManagerPageStateKind.ERROR && onRetry != null)
    val listScrollBehavior = behavior.takeIf { onRefresh == null }
    LaunchedEffect(suppressRefresh) {
        if (suppressRefresh) pullProgress = 0f
    }

    BoxWithConstraints(modifier.fillMaxSize()) {
        val useSmallBar = wide || maxWidth >= 600.dp
        val sideGutter = contentMaxWidth?.let { ((maxWidth - it) / 2).coerceAtLeast(0.dp) } ?: 0.dp
        val horizontalInsets = WindowInsets.displayCutout.union(WindowInsets.navigationBars).only(WindowInsetsSides.Horizontal)
        Scaffold(
            containerColor = MiuixTheme.colorScheme.surface,
            topBar = {
                GlassTopAppBar(
                    title = title,
                    expandable = !useSmallBar,
                    backdrop = backdrop,
                    progressiveBlur = backdrop != null,
                    isContentScrolled = listState.canScrollBackward,
                    navigationIcon = {
                        onBack?.let { callback ->
                            GlassIconButton(onClick = callback) {
                                Icon(
                                    rememberSymbolPainter(MiuixIcons.Symbol.ChevronBackward),
                                    stringResource(R.string.manager_back),
                                    Modifier.size(28.dp).graphicsLayer {
                                        scaleX = if (layoutDirection == LayoutDirection.Rtl) -1f else 1f
                                    },
                                )
                            }
                        }
                    },
                    scrollBehavior = behavior,
                    actions = {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            content = actions,
                        )
                    },
                )
            },
        ) { padding ->
            // Capture the full-bleed viewport outside horizontal cutout padding so top-bar blur reaches both edges.
            Box(
                Modifier
                    .fillMaxSize()
                    .then(if (backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier),
            ) {
                Column(Modifier.fillMaxSize().windowInsetsPadding(horizontalInsets)) {
                    if (fixedContent != null) {
                        Box(Modifier.padding(top = padding.calculateTopPadding(), start = sideGutter, end = sideGutter)) {
                            fixedContent()
                        }
                    }
                    val listTopPadding = if (fixedContent == null) padding.calculateTopPadding() else 0.dp
                    val safeBottom = maxOf(padding.calculateBottomPadding(), bottomPadding)
                    val density = LocalDensity.current
                    val stateBottom = maxOf(safeBottom, with(density) {
                        maxOf(WindowInsets.ime.getBottom(this), WindowInsets.captionBar.getBottom(this)).toDp()
                    })
                    val list: @Composable (Dp) -> Unit = { viewportHeight ->
                        // Keep one list and one search-field composition across result changes.
                        // Replacing the whole host would drop focus when a query becomes empty.
                        val target = pageState
                        val entryGap = when {
                            scrollingControl != null -> 12.dp
                            target != ManagerPageStateKind.CONTENT -> 0.dp
                            else -> pageContent.topPadding
                        }
                        val refreshReserve = if (target == ManagerPageStateKind.CONTENT && scrollingControl == null && pageContent.startsWithHeading) {
                            (12.dp - 8.dp) * pullProgress.coerceIn(0f, 1f)
                        } else 0.dp
                        val top = listTopPadding + entryGap + refreshReserve
                        Box(Modifier.fillMaxSize()) {
                            LazyColumn(
                                state = listState,
                                userScrollEnabled = target != ManagerPageStateKind.LOADING,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .scrollEndHaptic()
                                    .then(listScrollBehavior?.let { Modifier.nestedScroll(it.nestedScrollConnection) } ?: Modifier),
                                overscrollEffect = null,
                                contentPadding = PaddingValues(
                                    start = sideGutter,
                                    end = sideGutter,
                                    top = top,
                                    bottom = stateBottom + if (target == ManagerPageStateKind.CONTENT) 24.dp else 0.dp,
                                ),
                            ) {
                                if (scrollingControl != null) item("page-control", contentType = "page-control") {
                                    Box(Modifier.onSizeChanged { controlHeight = it.height }) { scrollingControl() }
                                }
                                if (target != ManagerPageStateKind.CONTENT) item("page-state", contentType = PageStart.Viewport) {
                                    val preceding = if (scrollingControl == null) 0.dp else with(density) { controlHeight.toDp() }
                                    ManagerPageStateHost(
                                        state = target,
                                        title = stateTitle,
                                        message = stateMessage,
                                        modifier = Modifier
                                            .animateItem()
                                            .fillMaxWidth()
                                            .height((viewportHeight - top - stateBottom - preceding).coerceAtLeast(0.dp)),
                                        actionText = stateActionText,
                                        onAction = onStateAction,
                                        onRetry = onRetry,
                                        content = {},
                                    )
                                }
                                if (target == ManagerPageStateKind.CONTENT) {
                                    if (scrollingControl == null) pageContent.packedContent(this)
                                    else pageContent.content(this)
                                }
                            }
                            if (target == ManagerPageStateKind.CONTENT) {
                                VerticalScrollBar(
                                    adapter = scrollBarAdapter,
                                    modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight(),
                                    trackPadding = PaddingValues(
                                        top = listTopPadding,
                                        bottom = safeBottom,
                                    ),
                                    topAppBarScrollBehavior = behavior,
                                )
                            }
                        }
                    }

                    val viewportModifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .overScrollVertical(
                            isEnabled = { pageState != ManagerPageStateKind.LOADING },
                            onOffsetChanged = { behavior.state.overscrollOffset = it },
                        )
                    BoxWithConstraints(viewportModifier) {
                        if (onRefresh != null) {
                            val refreshState = key(suppressRefresh) { rememberPullToRefreshState() }
                            PullToRefresh(
                                isRefreshing = isRefreshing && !suppressRefresh,
                                onRefresh = { if (!suppressRefresh && !isRefreshing) onRefresh() },
                                enabled = !suppressRefresh,
                                pullToRefreshState = refreshState,
                                onPullProgress = { pullProgress = it },
                                topAppBarScrollBehavior = behavior,
                                showSuccessOnCompletion = false,
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(top = listTopPadding + 12.dp),
                            ) {
                                // Measure messages in the remaining refresh viewport, not behind the header.
                                BoxWithConstraints(Modifier.fillMaxSize()) { list(maxHeight) }
                            }
                        } else {
                            list(maxHeight)
                        }
                    }
                }
            }
        }
    }
}

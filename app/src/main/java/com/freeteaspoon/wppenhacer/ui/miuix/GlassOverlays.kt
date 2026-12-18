package com.freeteaspoon.wppenhacer.ui.miuix

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.*
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.glass.*
import top.yukonga.miuix.kmp.material.GlassShadow
import top.yukonga.miuix.kmp.material.GlassShadows
import top.yukonga.miuix.kmp.material.isRenderEffectSupported
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.nav.core.LocalNavTransitionScope
import top.yukonga.miuix.kmp.theme.MiuixTheme

internal val LocalPageBackdrop = staticCompositionLocalOf<LayerBackdrop?> { null }

@Composable
internal fun GlassOverlayHost(blur: Boolean, content: @Composable () -> Unit) {
    val backdrop = if (blur && android.os.Build.VERSION.SDK_INT >= 33 &&
        isRenderEffectSupported() && isRuntimeShaderSupported()
    ) rememberLayerBackdrop(backgroundColor = MiuixTheme.colorScheme.surface) else null
    CompositionLocalProvider(LocalPageBackdrop provides backdrop) {
        Scaffold(containerColor = Color.Transparent, contentWindowInsets = WindowInsets(0, 0, 0, 0)) { _ ->
            val capture = if (backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier
            Box(Modifier.fillMaxSize().then(capture)) { content() }
        }
    }
}

@Composable
internal fun Os4Dialog(
    show: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    summary: String? = null,
    onDismissFinished: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    var mounted by remember { mutableStateOf(show) }
    if (show) mounted = true
    if (!mounted) return
    var retainedTitle by remember { mutableStateOf(title) }
    var retainedSummary by remember { mutableStateOf(summary) }
    if (show) {
        retainedTitle = title
        retainedSummary = summary
    }
    val latestShow by rememberUpdatedState(show)
    GlassDialog(
        show = show,
        onDismissRequest = onDismissRequest,
        backdrop = LocalPageBackdrop.current,
        modifier = modifier,
        title = retainedTitle,
        summary = retainedSummary,
        onDismissFinished = {
            if (!latestShow) mounted = false
            onDismissFinished?.invoke()
        },
        content = content,
    )
}

/** Destination/visit-owned Glass menu host outside backdrop capture, matching HyperLPA's Os4MenuHost. */
@Composable
internal fun GlassMenuPage(active: Boolean = true, content: @Composable () -> Unit) {
    val navScope = LocalNavTransitionScope.current
    val routeActive by remember(active, navScope) {
        derivedStateOf { active && navScope.relativeDepth >= -0.001f && navScope.relativeDepth <= 0.001f }
    }
    // A return to a retained page starts a new visit with any prior menu closed.
    val visit = rememberUpdatedState(remember(routeActive) { if (routeActive) Any() else null })
    val menus = remember { MenuHost { visit.value } }
    val scene = if (menus.layers.isNotEmpty() && LocalPageBackdrop.current != null) {
        rememberLayerBackdrop(backgroundColor = MiuixTheme.colorScheme.surface)
    } else null
    CompositionLocalProvider(LocalMenus provides menus) {
        Box(Modifier.fillMaxSize()) {
            val capture = if (scene != null) Modifier.layerBackdrop(scene) else Modifier
            Box(Modifier.matchParentSize().then(capture)) { content() }
            menus.layers.toMap().forEach { (token, menu) -> key(token) { menu(scene) } }
        }
    }
}

@Composable
internal fun GlassAction(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    role: GlassDialogButtonRole = GlassDialogButtonRole.Normal,
) {
    val haptic = LocalHapticFeedback.current
    GlassDialogButton(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
            onClick()
        },
        modifier = modifier,
        enabled = enabled,
        role = role,
    ) { Text(text, style = MiuixTheme.textStyles.button) }
}

@Composable
internal fun GlassPicker(
    items: List<String>,
    selectedIndex: Int,
    title: String,
    onSelectedIndexChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    summary: String? = null,
    enabled: Boolean = true,
    showValue: Boolean = true,
    titleColor: BasicComponentColors = BasicComponentDefaults.titleColor(),
    insideMargin: PaddingValues = BasicComponentDefaults.InsideMargin,
    onExpandedChange: ((Boolean) -> Unit)? = null,
) {
    GlassDropdownPreference(
        items = items,
        selectedIndex = selectedIndex,
        title = title,
        titleColor = titleColor,
        backdrop = LocalPageBackdrop.current,
        onSelectedIndexChange = onSelectedIndexChange,
        modifier = modifier,
        summary = summary?.takeUnless { showValue && it == items.getOrNull(selectedIndex) },
        enabled = enabled,
        showValue = showValue,
        insideMargin = insideMargin,
        onExpandedChange = onExpandedChange,
    )
}

private class MenuHost(val visit: () -> Any?) {
    val layers = mutableStateMapOf<Any, @Composable BoxScope.(LayerBackdrop?) -> Unit>()
}

private val LocalMenus = staticCompositionLocalOf<MenuHost> { error("Missing GlassMenuPage") }

@Composable
internal fun GlassMenu(
    entries: List<DropdownEntry>,
    enabled: Boolean = true,
    collapseOnSelection: Boolean = entries.size <= 1,
    flatAnchor: Boolean = false,
    shadow: GlassShadow = GlassShadows.Regular,
    content: @Composable () -> Unit,
) {
    if (!enabled) return
    val host = LocalMenus.current
    val haptic = LocalHapticFeedback.current
    val anchor = rememberGlassPopupAnchor()
    val token = remember { Any() }
    var openedOn by remember { mutableStateOf<Any?>(null) }
    var show by remember { mutableStateOf(false) }
    val entriesWithHaptics = entries.map { entry ->
        entry.copy(items = entry.items.map { item ->
            item.withFeedback { haptic.performHapticFeedback(HapticFeedbackType.Confirm) }
        })
    }
    val menu: @Composable BoxScope.(LayerBackdrop?) -> Unit = { scene ->
        GlassIconDropdownMenu(
            show = show && openedOn === host.visit(),
            onDismissRequest = { show = false },
            anchor = anchor,
            anchorContent = content,
            entries = entriesWithHaptics,
            collapseOnSelection = collapseOnSelection,
            backdrop = scene,
            onDismissFinished = {
                show = false
                openedOn = null
            },
        )
    }
    val current = rememberUpdatedState(menu)
    if (openedOn != null) {
        DisposableEffect(host, token) {
            host.layers[token] = { scene -> current.value.invoke(this, scene) }
            onDispose { host.layers.remove(token) }
        }
    }
    val size = GlassTopAppBarDefaults.ButtonSize
    val modifier = Modifier.glassPopupAnchor(anchor, cornerRadius = size / 2, floating = !flatAnchor)
    val open = open@{
        val destination = host.visit() ?: return@open
        if (!show || openedOn !== destination) {
            haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
            openedOn = destination
            show = true
        }
    }
    val icon: @Composable () -> Unit = {
        Box(Modifier.glassPopupAnchorContent(anchor), contentAlignment = Alignment.Center) { content() }
    }
    if (flatAnchor) {
        GlassIconButton(
            onClick = open,
            modifier = modifier,
            size = size,
            fill = Color.Transparent,
            stroke = null,
            shadow = null,
            content = icon,
        )
    } else {
        GlassIconButton(
            onClick = open,
            modifier = modifier,
            size = size,
            shadow = shadow,
            content = icon,
        )
    }
}

private fun DropdownItem.withFeedback(feedback: () -> Unit): DropdownItem = copy(
    onClick = onClick?.let { action -> { feedback(); action() } },
    children = children?.map { it.withFeedback(feedback) },
)

@Composable
internal fun GlassOptions(
    open: Boolean,
    bounds: Rect,
    items: List<DropdownItem>,
    onDismiss: () -> Unit,
    onClosed: () -> Unit,
) {
    val host = LocalMenus.current
    val haptic = LocalHapticFeedback.current
    val token = remember { Any() }
    val openedOn = remember { host.visit() }
    val menu: @Composable BoxScope.(LayerBackdrop?) -> Unit = { scene ->
        GlassSecondaryPopup(
            show = open && openedOn === host.visit(),
            onDismissRequest = onDismiss,
            onDismissFinished = onClosed,
            anchorBounds = bounds,
            backdrop = scene,
        ) {
            items.forEach { item ->
                GlassPopupItem(
                    text = item.text,
                    selected = item.selected,
                    enabled = item.enabled,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                        item.onClick?.invoke()
                    },
                )
            }
        }
    }
    val current = rememberUpdatedState(menu)
    DisposableEffect(host, token) {
        host.layers[token] = { scene -> current.value.invoke(this, scene) }
        onDispose { host.layers.remove(token) }
    }
}

@Composable
internal fun GlassMultiSelect(
    title: String,
    titleColor: BasicComponentColors,
    summary: String?,
    items: List<DropdownItem>,
    enabled: Boolean,
) {
    val haptic = LocalHapticFeedback.current
    var bounds by remember { mutableStateOf(Rect.Zero) }
    var open by remember { mutableStateOf(false) }
    var mounted by remember { mutableStateOf(false) }
    BasicComponent(
        title = title,
        titleColor = titleColor,
        summary = summary,
        enabled = enabled,
        holdDownState = mounted,
        modifier = Modifier.onGloballyPositioned { if (!mounted) bounds = it.boundsInWindow() },
        endActions = { DropdownArrowEndAction(MiuixTheme.colorScheme.onSurfaceVariantActions) },
        onClick = {
            if (enabled && !bounds.isEmpty && !open) {
                haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                mounted = true
                open = true
            }
        },
    )
    if (mounted) {
        GlassOptions(open && enabled, bounds, items, { open = false }, { mounted = false; open = false })
    }
}

/* About composition adapted from Language Selector 1220669f, Apache-2.0,
 * and Mishka e855709c, GPL-3.0. Product branding and dependencies belong to WaEnhancer. */
@file:OptIn(top.yukonga.miuix.kmp.interfaces.ExperimentalScrollBarApi::class)

package com.freeteaspoon.wppenhacer.ui.miuix

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.freeteaspoon.wppenhacer.BuildConfig
import com.freeteaspoon.wppenhacer.R
import top.yukonga.miuix.kmp.basic.DropdownEntry
import top.yukonga.miuix.kmp.basic.DropdownItem
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.VerticalScrollBar
import top.yukonga.miuix.kmp.blur.BlendColorEntry
import top.yukonga.miuix.kmp.blur.BlurBlendMode
import top.yukonga.miuix.kmp.blur.BlurColors
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.drawBackdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.blur.textureBlurEffect
import top.yukonga.miuix.kmp.glass.GlassCard
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.ChevronBackward
import top.yukonga.miuix.kmp.icon.symbol.More
import top.yukonga.miuix.kmp.material.isRenderEffectSupported
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.symbol.rememberSymbolPainter
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

data class AboutDependency(
    val name: String,
    val summary: String,
    val url: String?,
)

data class AboutUiState(
    val title: String,
    val appName: String,
    val versionName: String,
    val versionCode: Int,
    val sourceUrl: String,
    val dependencies: List<AboutDependency>,
)

data class AboutScreenActions(
    val onBack: () -> Unit,
    val onOpenUrl: (String) -> Unit,
    val onCredits: () -> Unit,
)

@Composable
internal fun ManagerAboutScreen(navigateBack: () -> Unit, onCredits: () -> Unit) {
    val uriHandler = LocalUriHandler.current
    val state = AboutUiState(
        title = stringResource(R.string.about),
        appName = stringResource(R.string.app_name),
        versionName = BuildConfig.VERSION_NAME,
        versionCode = BuildConfig.VERSION_CODE,
        sourceUrl = BuildConfig.GITHUB_REPOSITORY_URL,
        dependencies = remember { staticDependencies() },
    )

    AboutScreenContent(
        state = state,
        actions = AboutScreenActions(
            onBack = navigateBack,
            onOpenUrl = { url -> runCatching { uriHandler.openUri(url) } },
            onCredits = onCredits,
        ),
    )
}

@Composable
private fun AboutScreenContent(
    state: AboutUiState,
    actions: AboutScreenActions,
) {
    val scrollBehavior = MiuixScrollBehavior()
    val lazyListState = rememberLazyListState()
    val scrollProgressState = remember {
        derivedStateOf {
            when {
                lazyListState.firstVisibleItemIndex > 0 -> 1f
                else -> {
                    val spacer = lazyListState.layoutInfo.visibleItemsInfo
                        .firstOrNull { it.key == "logoSpacer" }
                    if (spacer != null && spacer.size > 0) {
                        (lazyListState.firstVisibleItemScrollOffset.toFloat() / spacer.size)
                            .coerceIn(0f, 1f)
                    } else {
                        0f
                    }
                }
            }
        }
    }
    val showTitle by remember { derivedStateOf { scrollProgressState.value >= 0.45f } }
    val titleAlpha = animateFloatAsState(if (showTitle) 1f else 0f, tween(200), label = "About title")
    val barBackdrop = rememberManagerBackdrop()

    Scaffold(
        topBar = {
            GlassTopAppBar(
                title = state.title,
                expandable = false,
                backdrop = barBackdrop,
                progressiveBlur = barBackdrop != null,
                isContentScrolled = lazyListState.canScrollBackward,
                titleAlpha = { titleAlpha.value },
                backgroundAlpha = {
                    if (barBackdrop == null) {
                        val p = ((scrollProgressState.value - 0.45f) / 0.55f).coerceIn(0f, 1f)
                        1f - (1f - p) * (1f - p)
                    } else {
                        1f
                    }
                },
                scrollBehavior = scrollBehavior,
                navigationIcon = {
                    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
                    GlassIconButton(onClick = actions.onBack) {
                        Icon(
                            painter = rememberSymbolPainter(MiuixIcons.Symbol.ChevronBackward),
                            contentDescription = stringResource(R.string.manager_back),
                            modifier = Modifier.size(28.dp).graphicsLayer { scaleX = if (rtl) -1f else 1f },
                        )
                    }
                },
                actions = {
                    GlassMenu(
                        entries = listOf(
                            DropdownEntry(
                                listOf(
                                    DropdownItem(stringResource(R.string.manager_credits), onClick = actions.onCredits),
                                ),
                            ),
                        ),
                    ) {
                        Icon(
                            painter = rememberSymbolPainter(MiuixIcons.Symbol.More),
                            contentDescription = stringResource(R.string.manager_more),
                            modifier = Modifier.size(28.dp),
                        )
                    }
                },
            )
        },
        contentWindowInsets = WindowInsets.systemBars
            .union(WindowInsets.displayCutout)
            .only(WindowInsetsSides.Horizontal),
    ) { innerPadding ->
        Box(modifier = if (barBackdrop != null) Modifier.layerBackdrop(barBackdrop) else Modifier) {
            AboutContent(
                state = state,
                actions = actions,
                innerPadding = innerPadding,
                scrollBehavior = scrollBehavior,
                lazyListState = lazyListState,
                scrollProgress = { scrollProgressState.value },
            )
        }
    }
}

@Composable
private fun AboutContent(
    state: AboutUiState,
    actions: AboutScreenActions,
    innerPadding: PaddingValues,
    scrollBehavior: ScrollBehavior,
    lazyListState: LazyListState,
    scrollProgress: () -> Float,
) {
    val layoutDirection = LocalLayoutDirection.current
    val density = LocalDensity.current
    val isDark = LocalManagerDarkMode.current
    val blurEnabled = LocalManagerBlurEnabled.current && isRuntimeShaderSupported() && isRenderEffectSupported()
    val contentBackdrop = if (blurEnabled) rememberLayerBackdrop() else null
    val logoBlendColors = remember(isDark) {
        if (isDark) {
            listOf(
                BlendColorEntry(Color(0xE6A1A1A1.toInt()), BlurBlendMode.ColorDodge),
                BlendColorEntry(Color(0x4DE6E6E6), BlurBlendMode.LinearLight),
                BlendColorEntry(Color(0xFF1AF500.toInt()), BlurBlendMode.Lab),
            )
        } else {
            listOf(
                BlendColorEntry(Color(0xCC4A4A4A.toInt()), BlurBlendMode.ColorBurn),
                BlendColorEntry(Color(0xFF4F4F4F.toInt()), BlurBlendMode.LinearLight),
                BlendColorEntry(Color(0xFF1AF200.toInt()), BlurBlendMode.Lab),
            )
        }
    }
    var logoHeight by remember { mutableStateOf(300.dp) }
    val versionProgress = { ((scrollProgress() - 0.05f) / 0.15f).coerceIn(0f, 1f) }
    val projectNameProgress = { ((scrollProgress() - 0.20f) / 0.15f).coerceIn(0f, 1f) }
    val iconProgress = { ((scrollProgress() - 0.35f) / 0.15f).coerceIn(0f, 1f) }
    val scrollPadding = PaddingValues(
        top = innerPadding.calculateTopPadding(),
        start = innerPadding.calculateStartPadding(layoutDirection),
        end = innerPadding.calculateEndPadding(layoutDirection),
    )
    val logoPadding = PaddingValues(
        top = innerPadding.calculateTopPadding() + 40.dp,
        start = innerPadding.calculateStartPadding(layoutDirection),
        end = innerPadding.calculateEndPadding(layoutDirection),
    )
    val projects = remember(state.appName, state.sourceUrl, state.dependencies) {
        listOf(
            AboutDependency(
                name = state.appName,
                summary = state.sourceUrl.removePrefix("https://"),
                url = state.sourceUrl,
            ),
        ) + state.dependencies
    }
    val monochromeMarkTint = if (isDark) Color.White else Color.Black

    HyperOsAboutBackground(
        modifier = Modifier.fillMaxSize(),
        backdropModifier = if (contentBackdrop != null) Modifier.layerBackdrop(contentBackdrop) else Modifier,
        dynamicBackground = blurEnabled,
        alpha = { 1f - scrollProgress() },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    top = logoPadding.calculateTopPadding() + 52.dp,
                    start = logoPadding.calculateStartPadding(layoutDirection),
                    end = logoPadding.calculateEndPadding(layoutDirection),
                )
                .onSizeChanged { size ->
                    with(density) { logoHeight = size.height.toDp() }
                },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(100.dp)
                    .clipToBounds()
                    .graphicsLayer {
                        val progress = iconProgress()
                        alpha = 1f - progress
                        scaleX = 1f - progress * 0.05f
                        scaleY = 1f - progress * 0.05f
                    },
            ) {
                Image(
                    modifier = Modifier
                        .requiredSize(100.dp)
                        .then(
                            if (contentBackdrop != null) {
                                Modifier.aboutGlass(
                                    backdrop = contentBackdrop,
                                    shape = RoundedCornerShape(0.dp),
                                    blurRadius = 150f,
                                    colors = BlurColors(blendColors = logoBlendColors),
                                    fallback = monochromeMarkTint,
                                    contentBlendMode = BlendMode.DstIn,
                                )
                            } else {
                                Modifier
                            }
                        ),
                    painter = painterResource(R.drawable.manager_about_mark),
                    colorFilter = ColorFilter.tint(monochromeMarkTint),
                    contentDescription = null,
                )
            }
            Text(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 5.dp)
                    .graphicsLayer {
                        val progress = projectNameProgress()
                        alpha = 1f - progress
                        scaleX = 1f - progress * 0.05f
                        scaleY = 1f - progress * 0.05f
                    }
                    .then(
                        if (contentBackdrop != null) {
                            Modifier.aboutGlass(
                                backdrop = contentBackdrop,
                                shape = RoundedCornerShape(16.dp),
                                blurRadius = 150f,
                                colors = BlurColors(blendColors = logoBlendColors),
                                fallback = MiuixTheme.colorScheme.onBackground,
                                contentBlendMode = BlendMode.DstIn,
                            )
                        } else {
                            Modifier
                        }
                    ),
                text = state.appName,
                color = MiuixTheme.colorScheme.onBackground,
                fontWeight = FontWeight.Bold,
                fontSize = 35.sp,
            )
            Text(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        val progress = versionProgress()
                        alpha = 1f - progress
                        scaleX = 1f - progress * 0.05f
                        scaleY = 1f - progress * 0.05f
                    },
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                text = "v${state.versionName} (${state.versionCode})",
                fontSize = 14.sp,
                textAlign = TextAlign.Center,
            )
        }

        Box(Modifier.fillMaxSize()) {
            LazyColumn(
                state = lazyListState,
                modifier = Modifier
                    .fillMaxSize()
                    .scrollEndHaptic()
                    .overScrollVertical(onOffsetChanged = { scrollBehavior.state.overscrollOffset = it })
                    .nestedScroll(scrollBehavior.nestedScrollConnection),
                contentPadding = PaddingValues(
                    top = scrollPadding.calculateTopPadding(),
                    start = scrollPadding.calculateStartPadding(layoutDirection),
                    end = scrollPadding.calculateEndPadding(layoutDirection),
                ),
                overscrollEffect = null,
            ) {
                item(key = "logoSpacer") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(
                                (logoHeight + 52.dp + logoPadding.calculateTopPadding() -
                                    scrollPadding.calculateTopPadding() + 126.dp).coerceAtLeast(0.dp),
                            ),
                        contentAlignment = Alignment.TopCenter,
                        content = {},
                    )
                }
                item(key = "about") {
                    Box {
                        Spacer(Modifier.fillParentMaxHeight())
                        Column(modifier = Modifier.padding(bottom = 12.dp)) {
                            SmallTitle(text = stringResource(R.string.manager_open_source), modifier = Modifier.semantics { heading() })
                            GlassCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp)
                                    .padding(bottom = 12.dp),
                            ) {
                                projects.forEach { project ->
                                    ArrowPreference(
                                        title = project.name,
                                        summary = project.summary,
                                        enabled = project.url != null,
                                        onClick = { project.url?.let(actions.onOpenUrl) },
                                    )
                                }
                            }
                            Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.systemBars))
                        }
                    }
                }
            }
            VerticalScrollBar(
                adapter = rememberMeasuredScrollBarAdapter(lazyListState),
                modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight(),
                trackPadding = scrollPadding,
                topAppBarScrollBehavior = scrollBehavior,
            )
        }
    }
}

/** Retain readable artwork when a renderer returns an empty blur sample. */
private fun Modifier.aboutGlass(
    backdrop: LayerBackdrop,
    shape: Shape,
    blurRadius: Float,
    colors: BlurColors,
    fallback: Color,
    contentBlendMode: BlendMode = BlendMode.SrcOver,
): Modifier = drawBackdrop(
    backdrop = backdrop,
    shape = { shape },
    effects = { textureBlurEffect(blurRadiusX = blurRadius, blurRadiusY = blurRadius, colors = colors) },
    onDrawBehind = { drawRect(fallback) },
    contentBlendMode = contentBlendMode,
)

private fun staticDependencies(): List<AboutDependency> = listOf(
    "Miuix" to "https://github.com/compose-miuix-ui/miuix",
    "YukiHookAPI" to "https://github.com/HighCapable/YukiHookAPI",
    "KavaRef" to "https://github.com/HighCapable/KavaRef",
    "libsu" to "https://github.com/topjohnwu/libsu",
    "DexKit" to "https://github.com/LuckyPray/DexKit",
    "OkHttp" to "https://github.com/square/okhttp",
    "AndroidX" to "https://github.com/androidx/androidx",
    "Kotlin" to "https://github.com/JetBrains/kotlin",
    "Prism" to "https://github.com/PrismJS/prism",
    "Prism Live" to "https://github.com/PrismJS/live",
    "Bliss" to "https://github.com/LeaVerou/bliss",
    "libopus" to "https://github.com/xiph/opus",
    "libopusenc" to "https://github.com/xiph/libopusenc",
    "libogg" to "https://github.com/xiph/ogg",
).map { (name, url) -> AboutDependency(name, url.removePrefix("https://"), url) }

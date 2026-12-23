package com.freeteaspoon.wppenhacer.ui.miuix

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.freeteaspoon.wppenhacer.R
import top.yukonga.miuix.kmp.basic.NavigationItem
import top.yukonga.miuix.kmp.basic.NavigationRail
import top.yukonga.miuix.kmp.basic.NavigationRailItem
import top.yukonga.miuix.kmp.basic.NavigationRailValue
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SnackbarHost
import top.yukonga.miuix.kmp.basic.SnackbarHostState
import top.yukonga.miuix.kmp.basic.rememberNavigationRailState
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.glass.GlassNavigationBar
import top.yukonga.miuix.kmp.glass.GlassNavigationItem
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.HomeScreen
import top.yukonga.miuix.kmp.icon.symbol.Settings
import top.yukonga.miuix.kmp.icon.symbol.Tasks
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PagerGestureNestedScrollConnection
import top.yukonga.miuix.kmp.utils.PagerNavigationSpringSpec
import top.yukonga.miuix.kmp.utils.pagerGestureOverride

@Composable
internal fun ManagerMainShell(
    state: ManagerUiState,
    onNavigate: (ManagerRoute) -> Unit,
    snackbarHostState: SnackbarHostState,
    rootTabBack: RootTabBackState,
) {
    var searching by rememberSaveable { mutableStateOf(false) }
    val homeLabel = stringResource(R.string.manager_home)
    val featuresLabel = stringResource(R.string.manager_features)
    val toolsLabel = stringResource(R.string.manager_tools)
    val destinations = remember(homeLabel, featuresLabel, toolsLabel) {
        listOf(
            NavigationItem(homeLabel, homeScreenSymbolVector),
            NavigationItem(featuresLabel, tasksSymbolVector),
            NavigationItem(toolsLabel, settingsSymbolVector),
        )
    }
    val pager = rememberPagerState(pageCount = { destinations.size })
    var retainAllPages by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        withFrameNanos { }
        retainAllPages = true
    }
    val navigation = rememberPrimaryPagerNavigationState(
        pager,
        rememberSystemAnimationsEnabled(),
        rootTabBack,
    )
    LaunchedEffect(pager.currentPage) { navigation.syncPage() }
    DisposableEffect(navigation) { onDispose(navigation::dispose) }
    rootTabBack.onBack = remember(navigation) {
        { navigation.navigateTo(0) }
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide = maxWidth >= 600.dp
        val expanded = maxWidth >= 1200.dp
        val content: @Composable (Modifier, Dp) -> Unit = { modifier, bottomPadding ->
            val flingBehavior = PagerDefaults.flingBehavior(pager, snapAnimationSpec = PagerNavigationSpringSpec)
            HorizontalPager(
                state = pager,
                modifier = modifier.pagerGestureOverride(pager, flingBehavior),
                userScrollEnabled = false,
                beyondViewportPageCount = if (retainAllPages) destinations.lastIndex else 1,
                flingBehavior = flingBehavior,
                pageNestedScrollConnection = PagerGestureNestedScrollConnection,
                overscrollEffect = null,
                verticalAlignment = Alignment.Top,
                key = { PrimaryDestination.entries[it].name },
            ) { page ->
                ManagerPrimaryDestinationScreen(
                    destination = PrimaryDestination.entries[page],
                    state = state,
                    wide = wide,
                    bottomPadding = bottomPadding,
                    onNavigate = onNavigate,
                    onSearch = { searching = true },
                    onSelectPrimary = { navigation.navigateTo(it.ordinal) },
                )
            }
        }
        if (wide) {
            val rail = rememberNavigationRailState(
                initialValue = if (expanded) NavigationRailValue.Expanded else NavigationRailValue.Collapsed,
            )
            LaunchedEffect(expanded) { if (expanded) rail.expand() else rail.collapse() }
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                contentWindowInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout).union(WindowInsets.ime),
                snackbarHost = { SnackbarHost(state = snackbarHostState) },
            ) { _ ->
                Row(Modifier.fillMaxSize().background(MiuixTheme.colorScheme.surface)) {
                    NavigationRail(state = rail) {
                        destinations.forEachIndexed { index, item ->
                            NavigationRailItem(
                                selected = navigation.selectedPage == index,
                                onClick = { navigation.navigateTo(index) },
                                icon = item.icon,
                                label = item.label,
                                modifier = Modifier.testTag(primaryNavigationTag(index)),
                            )
                        }
                    }
                    content(
                        Modifier.weight(1f).consumeWindowInsets(
                            WindowInsets.displayCutout.union(WindowInsets.navigationBars).only(WindowInsetsSides.Start),
                        ),
                        0.dp,
                    )
                }
            }
        } else {
            val backdrop = rememberManagerBackdrop()
            val showLabels = state.appearance.navigationContent == ManagerNavigationContent.ICON_AND_TEXT
            val glassNavigationItems = remember(destinations, showLabels) {
                destinations.map { item ->
                    GlassNavigationItem(
                        icon = item.icon,
                        label = item.label.takeIf { showLabels },
                        contentDescription = item.label,
                    )
                }
            }
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = MiuixTheme.colorScheme.surface,
                contentWindowInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout).union(WindowInsets.ime),
                snackbarHost = { SnackbarHost(state = snackbarHostState) },
                bottomBar = {
                    GlassNavigationBar(
                        modifier = Modifier.padding(horizontal = 24.dp),
                        items = glassNavigationItems,
                        selectedIndex = navigation.selectedPage,
                        onSelect = navigation::navigateTo,
                        backdrop = backdrop,
                    )
                },
            ) { padding ->
                content(
                    Modifier.fillMaxSize().then(if (backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier),
                    padding.calculateBottomPadding(),
                )
            }
        }
        // Cover both the compact bar and the wide rail, outside the pager's gesture handling.
        ManagerSearchOverlay(
            state = state,
            expanded = searching,
            onDismiss = { searching = false },
            onNavigate = { target ->
                if (searching) {
                    searching = false
                    onNavigate(target)
                }
            },
        )
    }
}

internal fun primaryNavigationTag(index: Int): String = "primary-nav-${PrimaryDestination.entries[index].name}"

private val homeScreenSymbolVector by lazy { MiuixIcons.Symbol.HomeScreen.toImageVector() }
private val settingsSymbolVector by lazy { MiuixIcons.Symbol.Settings.toImageVector() }
private val tasksSymbolVector by lazy { MiuixIcons.Symbol.Tasks.toImageVector() }

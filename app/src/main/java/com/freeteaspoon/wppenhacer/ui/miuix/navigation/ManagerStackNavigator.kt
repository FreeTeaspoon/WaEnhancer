package com.freeteaspoon.wppenhacer.ui.miuix.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.freeteaspoon.wppenhacer.ui.miuix.GlassMenuPage
import top.yukonga.miuix.kmp.nav.core.NavBackStack
import top.yukonga.miuix.kmp.nav.core.NavCornerClipMode
import top.yukonga.miuix.kmp.nav.core.NavDisplay
import top.yukonga.miuix.kmp.nav.core.NavDisplayEffects
import top.yukonga.miuix.kmp.nav.core.NavKey
import top.yukonga.miuix.kmp.nav.core.rememberNavSystemCornerRadius
import top.yukonga.miuix.kmp.nav.transition.NavSwipeDirection
import top.yukonga.miuix.kmp.nav.transition.NavTransitions
import top.yukonga.miuix.kmp.theme.MiuixTheme

internal sealed interface ManagerStackRoute : NavKey {
    data object Root : ManagerStackRoute
    data class Screen(val encoded: String) : ManagerStackRoute
}

internal const val MANAGER_ROOT_ROUTE = "manager-root"

/**
 * Miuix NavDisplay-backed manager stack.
 *
 * The stack mutates synchronously on accepted route actions, guarded by originating route and
 * stack membership so rapid taps and stale callbacks cannot push duplicate keys or over-pop.
 */
@Composable
internal fun ManagerStackNavigator(
    stack: NavBackStack,
    enablePredictiveBack: Boolean = true,
    onExitRoot: () -> Unit,
    content: @Composable (screen: String, push: (String) -> Unit, pop: () -> Unit) -> Unit,
) {
    fun pushFrom(expectedTop: ManagerStackRoute, screen: String) {
        if (stack.lastOrNull() != expectedTop) return
        val target = ManagerStackRoute.Screen(screen)
        if (stack.none { it == target }) {
            stack.add(target)
        }
    }

    fun popTop() {
        if (stack.size > 1) {
            stack.removeAt(stack.lastIndex)
        } else {
            onExitRoot()
        }
    }

    fun popFrom(expectedTop: ManagerStackRoute) {
        if (stack.size > 1 && stack.lastOrNull() == expectedTop) {
            stack.removeAt(stack.lastIndex)
        }
    }

    val currentContent = rememberUpdatedState(content)
    val swipeBackDirection = when (LocalLayoutDirection.current) {
        LayoutDirection.Rtl -> NavSwipeDirection.RightToLeft
        else -> NavSwipeDirection.LeftToRight
    }
    val systemCornerRadius = rememberNavSystemCornerRadius()
    val navCornerRadius = if (LocalWindowInfo.current.containerDpSize.width < 600.dp) systemCornerRadius else 0.dp

    NavDisplay(
        backStack = stack,
        onBack = ::popTop,
        transition = NavTransitions.MiuixDefault,
        enablePredictiveBack = enablePredictiveBack,
        effects = NavDisplayEffects(
            enableCornerClip = true,
            cornerClipRadius = navCornerRadius,
            cornerClipMode = NavCornerClipMode.Leading,
            dimAmount = 0.5f,
            blockInputDuringTransition = false,
            backdropColor = MiuixTheme.colorScheme.surface,
        ),
    ) {
        entry<ManagerStackRoute.Root>(swipeDismiss = swipeBackDirection) {
            GlassMenuPage(active = stack.lastOrNull() == ManagerStackRoute.Root) {
                currentContent.value(
                    MANAGER_ROOT_ROUTE,
                    { next -> pushFrom(ManagerStackRoute.Root, next) },
                    ::popTop,
                )
            }
        }
        entry<ManagerStackRoute.Screen>(swipeDismiss = swipeBackDirection) { entry ->
            GlassMenuPage(active = stack.lastOrNull() == entry) {
                currentContent.value(
                    entry.encoded,
                    { next -> pushFrom(entry, next) },
                    { popFrom(entry) },
                )
            }
        }
    }
}

/* Shared page geometry follows HyperLPA e613bb84, GPL-3.0. */
package com.freeteaspoon.wppenhacer.ui.miuix

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.freeteaspoon.wppenhacer.R
import dev.hyperkit.ui.HyperEmptyState
import dev.hyperkit.ui.HyperErrorState
import dev.hyperkit.ui.HyperLoadingState
import dev.hyperkit.ui.HyperPageStateHost
import dev.hyperkit.ui.HyperPageStateKind

@Composable
internal fun ManagerPageStateHost(
    state: HyperPageStateKind,
    title: String,
    message: String = "",
    modifier: Modifier = Modifier,
    stateModifier: Modifier = Modifier,
    actionText: String? = null,
    onAction: (() -> Unit)? = null,
    onRetry: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    HyperPageStateHost(state, modifier) { target ->
        Box(Modifier.fillMaxSize().then(stateModifier), contentAlignment = BiasAlignment(0f, -0.12f)) {
            when (target) {
                HyperPageStateKind.Content -> content()
                HyperPageStateKind.Loading -> HyperLoadingState(title)
                HyperPageStateKind.Empty -> HyperEmptyState(title, message, actionText = actionText, onAction = onAction)
                HyperPageStateKind.Error -> HyperErrorState(
                    title, message,
                    actionText = if (onRetry != null) stringResource(R.string.manager_try_again) else null,
                    onAction = onRetry,
                )
            }
        }
    }
}

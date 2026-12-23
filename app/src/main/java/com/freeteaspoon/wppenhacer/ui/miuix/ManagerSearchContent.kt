package com.freeteaspoon.wppenhacer.ui.miuix

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import com.freeteaspoon.wppenhacer.R
import dev.hyperkit.ui.HyperEmptyState
import dev.hyperkit.ui.HyperSearchButton
import dev.hyperkit.ui.HyperSearchOverlay
import top.yukonga.miuix.kmp.preference.ArrowPreference

@Composable
internal fun ManagerFeaturesScreen(
    wide: Boolean,
    bottomPadding: Dp,
    onNavigate: (ManagerRoute) -> Unit,
    onSearch: () -> Unit,
) {
    ManagerDetailScaffold(
        title = stringResource(R.string.manager_features),
        wide = wide,
        onBack = null,
        bottomPadding = bottomPadding,
        actions = { HyperSearchButton(onSearch, stringResource(R.string.manager_search_features)) },
    ) {
        managerGroupedCardItems("feature-categories", PreferenceSource.entries.map { source ->
            ManagerCardItem(source.name) {
                ArrowPreference(
                    preferenceSourceLabel(source),
                    summary = stringResource(
                        when (source) {
                            PreferenceSource.GENERAL -> R.string.manager_general_summary
                            PreferenceSource.HOME_SCREEN -> R.string.manager_home_screen_summary
                            PreferenceSource.CONVERSATION -> R.string.manager_conversation_summary
                            PreferenceSource.STATUS -> R.string.manager_status_summary
                            PreferenceSource.PRIVACY -> R.string.manager_privacy_summary
                            PreferenceSource.MEDIA -> R.string.manager_media_summary
                            PreferenceSource.CUSTOMIZE -> R.string.manager_customization_summary
                        },
                    ),
                    onClick = { onNavigate(ManagerRoute.PreferencePage(source)) },
                )
            }
        })
    }
}

@Composable
internal fun ManagerSearchOverlay(
    state: ManagerUiState,
    expanded: Boolean,
    onDismiss: () -> Unit,
    onNavigate: (ManagerRoute) -> Unit,
) {
    HyperSearchOverlay(
        expanded = expanded,
        label = stringResource(R.string.manager_search_features),
        onDismissRequest = onDismiss,
    ) { query ->
        if (query.isBlank()) return@HyperSearchOverlay
        val results = searchPreferenceSpecs(state.specs, query)
        if (results.isEmpty()) {
            item("empty") {
                HyperEmptyState(
                    title = stringResource(R.string.manager_no_results),
                    message = stringResource(R.string.manager_no_results_hint),
                    modifier = Modifier.fillMaxWidth().fillParentMaxHeight(0.7f),
                )
            }
        } else {
            managerGroupedCardItems("search-results", results.map { spec ->
                ManagerCardItem("${spec.source}:${spec.key}") {
                    ArrowPreference(
                        spec.title,
                        summary = listOf(preferenceSourceLabel(spec.source), spec.summary.orEmpty())
                            .filter(String::isNotBlank)
                            .joinToString(", "),
                        onClick = { if (expanded) onNavigate(preferenceRoute(state.specs, spec)) },
                    )
                }
            })
        }
    }
}

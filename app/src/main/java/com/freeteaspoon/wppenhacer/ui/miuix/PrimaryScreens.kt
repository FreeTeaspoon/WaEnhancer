package com.freeteaspoon.wppenhacer.ui.miuix

import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.provider.Settings
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.freeteaspoon.wppenhacer.BuildConfig
import com.freeteaspoon.wppenhacer.R
import com.highcapable.yukihookapi.YukiHook
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.CallRecording
import top.yukonga.miuix.kmp.icon.symbol.Info
import top.yukonga.miuix.kmp.icon.symbol.RecordingTape
import top.yukonga.miuix.kmp.icon.symbol.SearchDevice
import top.yukonga.miuix.kmp.icon.symbol.Theme
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.symbol.VariableSymbol
import top.yukonga.miuix.kmp.symbol.rememberSymbolPainter

private data class DestinationRow(
    val title: String,
    val summary: String,
    val route: ManagerRoute,
    val symbol: VariableSymbol,
)

@Composable
internal fun ManagerPrimaryDestinationScreen(
    destination: PrimaryDestination,
    state: ManagerUiState,
    wide: Boolean,
    bottomPadding: Dp,
    onNavigate: (ManagerRoute) -> Unit,
    onSelectPrimary: (PrimaryDestination) -> Unit,
) {
    when (destination) {
        PrimaryDestination.HOME -> ManagerHomeScreen(
            state = state,
            wide = wide,
            bottomPadding = bottomPadding,
            onOpenFeatures = { onSelectPrimary(PrimaryDestination.FEATURES) },
        )
        PrimaryDestination.FEATURES -> ManagerFeaturesScreen(state, wide, bottomPadding, onNavigate)
        PrimaryDestination.TOOLS -> ManagerToolsScreen(wide, bottomPadding, onNavigate)
    }
}

@SuppressLint("BatteryLife")
@Composable
private fun ManagerHomeScreen(
    state: ManagerUiState,
    wide: Boolean,
    bottomPadding: Dp,
    onOpenFeatures: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var frameworkActive by remember { mutableStateOf(YukiHook.Status.isModuleActive) }
    var runningVersions by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    DisposableEffect(lifecycle) {
        val observer = YukiHook.Status.observeFrameworkService(lifecycle) {
            frameworkActive = YukiHook.Status.isModuleActive
        }
        onDispose { observer?.unregister() }
    }
    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(receiverContext: Context, intent: Intent) {
                val packageName = intent.getStringExtra("PKG") ?: return
                runningVersions = runningVersions + (packageName to intent.getStringExtra("VERSION").orEmpty())
            }
        }
        ContextCompat.registerReceiver(
            context,
            receiver,
            IntentFilter(BuildConfig.APPLICATION_ID + ".RECEIVER_WPP"),
            ContextCompat.RECEIVER_EXPORTED,
        )
        context.sendBroadcast(Intent(BuildConfig.APPLICATION_ID + ".CHECK_WPP"))
        onDispose { runCatching { context.unregisterReceiver(receiver) } }
    }
    val featureSwitches = state.specs.filter {
        it.kind == PreferenceKind.SWITCH && !it.isManagerAppearancePreference()
    }
    val enabledFeatures = featureSwitches.count { state.preferences[it.key] == true }
    ManagerDetailScaffold(
        title = stringResource(R.string.app_name),
        wide = wide,
        onBack = null,
        bottomPadding = bottomPadding,
        actions = { ManagerRestartAction() },
    ) {
        item("wekit-dashboard", contentType = PageStart.Inset) {
            WeKitStyleHomeDashboard(
                moduleActive = frameworkActive || runningVersions.isNotEmpty(),
                enabledCount = enabledFeatures,
                totalCount = featureSwitches.size,
                whatsappVersion = runningVersions["com.whatsapp"],
                businessVersion = runningVersions["com.whatsapp.w4b"],
                onOpenFeatures = onOpenFeatures,
            )
        }
    }
}

@Composable
private fun ManagerFeaturesScreen(
    state: ManagerUiState,
    wide: Boolean,
    bottomPadding: Dp,
    onNavigate: (ManagerRoute) -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    val keyboard = LocalSoftwareKeyboardController.current
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = query.isNotBlank(),
    ) {
        query = ""
        keyboard?.hide()
    }
    ManagerSearchContent(
        state = state,
        query = query,
        onQueryChange = { query = it },
        onNavigate = onNavigate,
        title = stringResource(R.string.manager_features),
        wide = wide,
        onBack = null,
        bottomPadding = bottomPadding,
        showCategories = true,
    )
}

@SuppressLint("BatteryLife")
@Composable
private fun ManagerToolsScreen(wide: Boolean, bottomPadding: Dp, onNavigate: (ManagerRoute) -> Unit) {
    val context = LocalContext.current
    val powerManager = context.getSystemService(android.os.PowerManager::class.java)
    var batteryIgnored by remember { mutableStateOf(powerManager?.isIgnoringBatteryOptimizations(context.packageName) == true) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        batteryIgnored = powerManager?.isIgnoringBatteryOptimizations(context.packageName) == true
    }
    val rows = listOf(
        DestinationRow(stringResource(R.string.manager_recordings), stringResource(R.string.manager_recordings_summary), ManagerRoute.Recordings, MiuixIcons.Symbol.RecordingTape),
        DestinationRow(stringResource(R.string.call_recording_title), stringResource(R.string.manager_call_recording_summary), ManagerRoute.CallRecording, MiuixIcons.Symbol.CallRecording),
        DestinationRow(stringResource(R.string.manager_root_diagnostics), stringResource(R.string.manager_diagnostics_summary), ManagerRoute.Diagnostics, MiuixIcons.Symbol.SearchDevice),
        DestinationRow(stringResource(R.string.manager_appearance), stringResource(R.string.manager_appearance_summary), ManagerRoute.Appearance, MiuixIcons.Symbol.Theme),
        DestinationRow(stringResource(R.string.about), stringResource(R.string.manager_about_summary), ManagerRoute.About, MiuixIcons.Symbol.Info),
    )
    ManagerDetailScaffold(
        title = stringResource(R.string.manager_tools),
        wide = wide,
        onBack = null,
        bottomPadding = bottomPadding,
        actions = { ManagerRestartAction() },
    ) {
        managerGroupedCardItems(
            keyPrefix = "tools-destinations",
            items = rows.map { row ->
                ManagerCardItem(row.route.encode()) {
                    ArrowPreference(
                        title = row.title,
                        summary = row.summary,
                        startAction = {
                            Icon(
                                painter = rememberSymbolPainter(row.symbol),
                                contentDescription = null,
                                modifier = Modifier.padding(end = 6.dp).size(24.dp),
                            )
                        },
                        onClick = { onNavigate(row.route) },
                    )
                }
            },
        )
        item("configuration") {
            ManagerGroupCard {
                ArrowPreference(
                    title = stringResource(R.string.manager_configuration),
                    summary = stringResource(R.string.manager_configuration_summary),
                    onClick = { onNavigate(ManagerRoute.Configuration) },
                )
            }
        }
        item("maintenance") {
            ManagerGroupCard {
                ArrowPreference(
                    title = stringResource(R.string.manager_check_updates),
                    onClick = { onNavigate(ManagerRoute.Updates) },
                )
                ArrowPreference(
                    title = stringResource(R.string.manager_battery_optimization),
                    summary = stringResource(if (batteryIgnored) R.string.manager_permission_granted else R.string.manager_permission_needed),
                    onClick = {
                        context.startActivity(
                            Intent(
                                if (batteryIgnored) Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS
                                else Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                            ).apply {
                                if (!batteryIgnored) data = "package:${context.packageName}".toUri()
                            },
                        )
                    },
                )
            }
        }
    }
}

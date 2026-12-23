package com.freeteaspoon.wppenhacer.ui.miuix

import dev.hyperkit.ui.HyperDialogAction
import dev.hyperkit.ui.HyperDialog
import dev.hyperkit.ui.HyperPageStateKind
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Delete
import top.yukonga.miuix.kmp.icon.symbol.More
import top.yukonga.miuix.kmp.icon.symbol.Ok
import top.yukonga.miuix.kmp.icon.symbol.Share
import top.yukonga.miuix.kmp.symbol.rememberSymbolPainter
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.annotation.SuppressLint
import android.webkit.WebChromeClient
import android.webkit.WebView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import com.freeteaspoon.wppenhacer.R
import com.freeteaspoon.wppenhacer.utils.RootDiagnostics
import org.json.JSONObject
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Slider
import top.yukonga.miuix.kmp.basic.SliderDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.material.isRenderEffectSupported
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.io.File

@Composable
internal fun ManagerAppearanceScreen(
    appearance: ManagerAppearanceSettings,
    controller: PreferenceController,
    onBack: () -> Unit,
) {
    var densityDraft by remember(appearance.interfaceScale) {
        mutableStateOf(appearance.interfaceScale * 100f)
    }
    var showDensityDialog by remember { mutableStateOf(false) }
    val themeModes = ManagerThemeMode.entries
    val themeItems = listOf(
        stringResource(R.string.manager_theme_follow_system),
        stringResource(R.string.manager_theme_dark),
        stringResource(R.string.manager_theme_light),
    )
    val palettes = ManagerPaletteStyle.entries
    val paletteItems = stringArrayResource(R.array.manager_palette_labels).toList()
    val accents = ManagerAccent.entries.filter { it != ManagerAccent.CYAN || appearance.accent == ManagerAccent.CYAN }
    val accentLabels = stringArrayResource(R.array.manager_accent_labels)
    val accentItems = accents.map { accentLabels[it.ordinal] }
    val navigationModes = ManagerNavigationContent.entries
    val navigationItems = listOf(
        stringResource(R.string.manager_icons_and_text),
        stringResource(R.string.manager_icons_only),
    )
    val monetSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val blurSupported = isRenderEffectSupported() && isRuntimeShaderSupported()
    val themeSection = stringResource(R.string.manager_section_theme)
    val languageSection = stringResource(R.string.manager_section_language)
    val effectsSection = stringResource(R.string.manager_section_effects)
    val navigationSection = stringResource(R.string.manager_section_navigation)

    ManagerDetailScaffold(stringResource(R.string.manager_appearance), false, onBack, contentMaxWidth = null, fullWidthSafeInsets = true) {
        managerSection(themeSection, "theme")
        managerGroupedCardItems(
            keyPrefix = "appearance-theme",
            items = listOf(
                ManagerCardItem("mode") {
                    GlassPicker(
                        title = stringResource(R.string.manager_theme_mode),
                        items = themeItems,
                        selectedIndex = appearance.themeMode.ordinal,
                        onSelectedIndexChange = { index ->
                            controller.putManagerString(
                                ManagerAppearanceSettings.KEY_THEME_MODE,
                                when (themeModes[index]) {
                                    ManagerThemeMode.DARK -> "1"
                                    ManagerThemeMode.LIGHT -> "2"
                                    ManagerThemeMode.SYSTEM -> "0"
                                },
                            )
                        },
                    )
                },
                ManagerCardItem("monet") {
                    SwitchPreference(
                        checked = appearance.useMonet,
                        onCheckedChange = {
                            controller.putManagerString(
                                ManagerAppearanceSettings.KEY_COLOR_MODE,
                                if (it) "monet" else "preset",
                            )
                        },
                        title = stringResource(R.string.manager_monet),
                        summary = stringResource(R.string.manager_monet_summary),
                        enabled = monetSupported,
                    )
                    PreferenceReveal(visible = appearance.useMonet) {
                        Column {
                            GlassPicker(
                                title = stringResource(R.string.manager_palette_style),
                                items = paletteItems,
                                selectedIndex = palettes.indexOf(appearance.paletteStyle).coerceAtLeast(0),
                                enabled = appearance.useMonet,
                                onSelectedIndexChange = {
                                    controller.putManagerString(ManagerAppearanceSettings.KEY_PALETTE, palettes[it].name)
                                },
                            )
                            GlassPicker(
                                title = stringResource(R.string.manager_accent_colour),
                                items = accentItems,
                                selectedIndex = accents.indexOf(appearance.accent).coerceAtLeast(0),
                                enabled = appearance.useMonet,
                                onSelectedIndexChange = {
                                    controller.putManagerString(
                                        ManagerAppearanceSettings.KEY_COLOR_PRESET,
                                        accents[it].name.lowercase(),
                                    )
                                },
                            )
                            SwitchPreference(
                                checked = appearance.pureBlack,
                                onCheckedChange = {
                                    controller.putManagerBoolean(ManagerAppearanceSettings.KEY_PURE_BLACK, it)
                                },
                                title = stringResource(R.string.manager_pure_black),
                                summary = stringResource(R.string.manager_pure_black_summary),
                                enabled = appearance.useMonet,
                            )
                        }
                    }
                },
            ),
        )

        managerSection(languageSection, "language")
        managerGroupedCardItems(
            keyPrefix = "appearance-language",
            items = listOf(
                ManagerCardItem("english") {
                    SwitchPreference(
                        checked = appearance.forceEnglish,
                        onCheckedChange = {
                            controller.putManagerBoolean(
                                ManagerAppearanceSettings.KEY_FORCE_ENGLISH,
                                it,
                                restart = true,
                            )
                        },
                        title = stringResource(R.string.manager_force_english),
                        summary = stringResource(R.string.manager_force_english_summary),
                    )
                },
            ),
        )

        managerSection(effectsSection, "effects")
        managerGroupedCardItems(
            keyPrefix = "appearance-interface",
            items = listOf(
                ManagerCardItem("blur") {
                    SwitchPreference(
                        checked = appearance.blurEnabled && blurSupported,
                        onCheckedChange = {
                            controller.putManagerBoolean(ManagerAppearanceSettings.KEY_BLUR, it)
                        },
                        title = stringResource(R.string.manager_blur),
                        summary = stringResource(R.string.manager_blur_summary),
                        enabled = blurSupported,
                    )
                },
                ManagerCardItem("predictive-back") {
                    SwitchPreference(
                        checked = appearance.predictiveBack,
                        onCheckedChange = {
                            controller.putManagerBoolean(ManagerAppearanceSettings.KEY_PREDICTIVE_BACK, it)
                        },
                        title = stringResource(R.string.manager_predictive_back),
                        summary = stringResource(R.string.manager_predictive_back_summary),
                    )
                },
                ManagerCardItem("scale") {
                    ArrowPreference(
                        title = stringResource(R.string.manager_interface_scale),
                        summary = stringResource(R.string.manager_interface_scale_summary),
                        endActions = {
                            Text(
                                text = "${densityDraft.toInt()}%",
                                color = MiuixTheme.colorScheme.onSurfaceVariantActions,
                                fontSize = MiuixTheme.textStyles.body2.fontSize,
                            )
                        },
                        bottomAction = {
                            Slider(
                                value = densityDraft,
                                onValueChange = { densityDraft = it },
                                onValueChangeFinished = {
                                    controller.putManagerFloat(ManagerAppearanceSettings.KEY_SCALE, densityDraft / 100f)
                                },
                                modifier = Modifier.fillMaxWidth(),
                                valueRange = 80f..110f,
                                showKeyPoints = true,
                                keyPoints = listOf(80f, 90f, 100f, 110f),
                                magnetThreshold = .01f,
                                hapticEffect = SliderDefaults.SliderHapticEffect.Step,
                            )
                        },
                        onClick = { showDensityDialog = true },
                        holdDownState = showDensityDialog,
                    )
                },
            ),
        )

        managerSection(navigationSection, "navigation")
        managerGroupedCardItems(
            keyPrefix = "appearance-navigation",
            items = listOf(
                ManagerCardItem("mode") {
                    GlassPicker(
                        title = stringResource(R.string.manager_navigation_content),
                        items = navigationItems,
                        selectedIndex = navigationModes.indexOf(appearance.navigationContent).coerceAtLeast(0),
                        onSelectedIndexChange = {
                            controller.putManagerString(
                                ManagerAppearanceSettings.KEY_NAVIGATION_CONTENT,
                                navigationModes[it].name,
                            )
                        },
                    )
                },
            ),
        )
    }

    val resources = LocalResources.current
    ManagerTextInputDialog(
        show = showDensityDialog,
        title = stringResource(R.string.manager_interface_scale),
        summary = stringResource(R.string.manager_interface_scale_summary),
        initialValue = densityDraft.toInt().toString(),
        onDismiss = { showDensityDialog = false },
        keyboardType = KeyboardType.Number,
        maxLength = 3,
        inputFilter = { it.filter(Char::isDigit) },
        suffix = "%",
        confirmText = stringResource(R.string.manager_confirm),
        validate = { if (it.toIntOrNull() !in 80..110) resources.getString(R.string.manager_scale_range) else null },
        onConfirm = {
            controller.putManagerFloat(ManagerAppearanceSettings.KEY_SCALE, it.toInt() / 100f)
            showDensityDialog = false
        },
    )
}

@Composable
internal fun ManagerConfigurationScreen(controller: PreferenceController, onBack: () -> Unit) {
    val model: ManagerFileWorkflowViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
    val busy by model.busy.collectAsStateWithLifecycle()
    var confirmReset by rememberSaveable { mutableStateOf(false) }
    var importUri by remember { mutableStateOf<Uri?>(null) }
    var showImport by remember { mutableStateOf(false) }
    var afterDismiss by remember { mutableStateOf<(() -> Unit)?>(null) }
    val importFile = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { importUri = it; showImport = it != null }
    val exportFile = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        uri?.let(model::exportConfiguration)
    }
    ManagerDetailScaffold(stringResource(R.string.manager_configuration), false, onBack) {
        item("actions") { ManagerGroupCard {
            ArrowPreference(stringResource(R.string.manager_import), summary = stringResource(R.string.manager_import_summary),                 onClick = { importFile.launch(arrayOf("application/json", "text/json")) })
            ArrowPreference(stringResource(R.string.manager_export), summary = stringResource(R.string.manager_export_summary),                 onClick = { exportFile.launch("WaEnhancer-settings.json") })
        } }
        item("reset") { ManagerGroupCard {
            ArrowPreference(stringResource(R.string.manager_reset), summary = stringResource(R.string.manager_reset_summary),                 titleColor = top.yukonga.miuix.kmp.basic.BasicComponentDefaults.titleColor(color = MiuixTheme.colorScheme.error),
                onClick = { confirmReset = true })
        } }
    }
    ManagerOperationHost(model.operation)
    HyperDialog(show = confirmReset, title = stringResource(R.string.reset_settings), summary = stringResource(R.string.manager_reset_confirm), onDismissRequest = { confirmReset = false }, onDismissFinished = { val action = afterDismiss; afterDismiss = null; action?.invoke() }) {
        ManagerDialogActions({ confirmReset = false }, stringResource(R.string.manager_reset), destructive = true) {
            confirmReset = false
            afterDismiss = { model.resetConfiguration() }
        }
    }
    HyperDialog(show = showImport, title = stringResource(R.string.import_settings), summary = stringResource(R.string.manager_import_confirm), onDismissRequest = { showImport = false },
        onDismissFinished = { importUri = null; val action = afterDismiss; afterDismiss = null; action?.invoke() }) {
        ManagerDialogActions({ showImport = false }, stringResource(R.string.manager_import)) {
            val uri = importUri ?: return@ManagerDialogActions
            showImport = false
            afterDismiss = { model.importConfiguration(uri) }
        }
    }
}

@Composable
internal fun ManagerUpdatesScreen(onBack: () -> Unit) {
    val model: ManagerWorkflowViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
    val state by model.release.collectAsStateWithLifecycle()
    val context = LocalContext.current
    LaunchedEffect(model) { if (state.content == null) model.loadRelease() }
    ManagerDetailScaffold(
        stringResource(R.string.manager_check_updates), false, onBack,
        isRefreshing = state.refreshing,
        onRefresh = { model.loadRelease(true) },
        pageState = when {
            state.content != null -> HyperPageStateKind.Content
            state.error != null -> HyperPageStateKind.Error
            else -> HyperPageStateKind.Loading
        },
        stateTitle = if (state.error != null) stringResource(R.string.manager_check_updates) else stringResource(R.string.manager_loading),
        stateMessage = state.error.orEmpty(),
        onRetry = { model.loadRelease() },
    ) {
        state.content?.let { release ->
            item("release") { ManagerGroupCard {
                ArrowPreference(release.tag, summary = release.notes, onClick = {
                    context.startActivity(Intent(Intent.ACTION_VIEW, release.url.toUri()))
                })
            } }
        }
    }
    LaunchedEffect(state.error) {
        if (state.content != null) state.error?.let(ManagerSnackbarEvents::tryShow)
    }
}

@Composable
internal fun ManagerDiagnosticsScreen(onBack: () -> Unit) {
    val model: ManagerWorkflowViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
    val state by model.diagnostics.collectAsStateWithLifecycle()
    val fixing by model.hmaFixRunning.collectAsStateWithLifecycle()
    val fixingDenylist by model.denylistFixRunning.collectAsStateWithLifecycle()
    val restartRequired by model.hmaRestartRequired.collectAsStateWithLifecycle()
    var confirmFix by rememberSaveable { mutableStateOf(false) }
    var confirmDenylistFix by rememberSaveable { mutableStateOf(false) }
    val hmaBlockMessage = stringResource(R.string.diag_hma_disable)
    val denylistBlockMessage = stringResource(R.string.diag_denylist_disable)
    LaunchedEffect(model) { if (state.content == null) model.runDiagnostics() }
    ManagerDetailScaffold(
        stringResource(R.string.manager_root_diagnostics), false, onBack,
        isRefreshing = state.refreshing, refreshEnabled = !fixing && !fixingDenylist,
        onRefresh = { model.runDiagnostics(true) },
        pageState = when {
            state.content != null -> HyperPageStateKind.Content
            state.error != null -> HyperPageStateKind.Error
            else -> HyperPageStateKind.Loading
        },
        stateTitle = stringResource(if (state.error != null) R.string.manager_load_failed else R.string.manager_root_checking),
        stateMessage = state.error.orEmpty(),
        onRetry = { model.runDiagnostics() },
        actions = {
            val items = buildList {
                if (state.content.orEmpty().any { it.message == hmaBlockMessage }) add(top.yukonga.miuix.kmp.basic.DropdownItem(stringResource(R.string.diag_hma_fix), onClick = { confirmFix = true }))
                if (state.content.orEmpty().any { it.message == denylistBlockMessage }) add(top.yukonga.miuix.kmp.basic.DropdownItem(stringResource(R.string.diag_denylist_fix), onClick = { confirmDenylistFix = true }))
            }
            if (items.isNotEmpty()) GlassMenu(entries = listOf(top.yukonga.miuix.kmp.basic.DropdownEntry(items))) {
                top.yukonga.miuix.kmp.basic.Icon(
                    rememberSymbolPainter(MiuixIcons.Symbol.More),
                    stringResource(R.string.manager_more),
                    Modifier.size(28.dp),
                )
            }
        },
    ) {
        state.content?.let { logs ->
            val hasIssues = logs.any { it.type == RootDiagnostics.LogType.ERROR }
            item("summary") {
                ManagerGroupCard {
                    BasicComponent(
                        title = stringResource(if (hasIssues) R.string.manager_diagnostics_issues else R.string.manager_diagnostics_ok),
                    )
                }
            }
            if (logs.isNotEmpty()) {
                item("logs") {
                    ManagerGroupCard {
                        SelectionContainer {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                logs.forEach { log ->
                                    Text(
                                        text = log.message,
                                        style = MiuixTheme.textStyles.body1,
                                        fontWeight = if (log.type == RootDiagnostics.LogType.ERROR) FontWeight.Medium else FontWeight.Normal,
                                        fontFamily = if (log.raw) FontFamily.Monospace else null,
                                        color = if (log.type == RootDiagnostics.LogType.ERROR) MiuixTheme.colorScheme.error else MiuixTheme.colorScheme.onSurfaceContainer,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    ManagerOperationHost(model.diagnosticOperation)
    LaunchedEffect(state.error) { if (state.content != null) state.error?.let(ManagerSnackbarEvents::tryShow) }
    var afterRepairDismiss by remember { mutableStateOf<(() -> Unit)?>(null) }
    HyperDialog(show = confirmFix, title = stringResource(R.string.diag_hma_fix_confirm_title),
        summary = stringResource(R.string.diag_hma_fix_confirm_message),
        onDismissRequest = { confirmFix = false }, onDismissFinished = { val action = afterRepairDismiss; afterRepairDismiss = null; action?.invoke() }) {
        ManagerDialogActions({ confirmFix = false }, stringResource(R.string.diag_hma_fix_confirm)) {
            confirmFix = false
            afterRepairDismiss = { model.fixHideMyAppList() }
        }
    }
    HyperDialog(show = confirmDenylistFix, title = stringResource(R.string.diag_denylist_fix_confirm_title),
        summary = stringResource(R.string.diag_denylist_fix_confirm_message),
        onDismissRequest = { confirmDenylistFix = false }, onDismissFinished = { val action = afterRepairDismiss; afterRepairDismiss = null; action?.invoke() }) {
        ManagerDialogActions({ confirmDenylistFix = false }, stringResource(R.string.diag_hma_fix_confirm)) {
            confirmDenylistFix = false
            afterRepairDismiss = { model.fixMagiskDenylist() }
        }
    }
    HyperDialog(show = restartRequired && !fixing && !fixingDenylist, title = stringResource(R.string.diag_hma_fix_reboot_title),
        summary = stringResource(R.string.diag_hma_fix_reboot_message),
        onDismissRequest = model::dismissHmaRestart) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            HyperDialogAction(
                text = stringResource(R.string.diag_hma_fix_later),
                onClick = model::dismissHmaRestart,
                modifier = Modifier.weight(1f),
            )
            HyperDialogAction(
                text = stringResource(R.string.diag_hma_fix_reboot_now),
                onClick = { model.rebootAfterHmaFix() },
                modifier = Modifier.weight(1f),
                role = GlassDialogButtonRole.Primary,
            )
        }
    }
}

@Composable
internal fun ManagerCallRecordingScreen(state: ManagerUiState, controller: PreferenceController, onBack: () -> Unit) {
    val model: ManagerWorkflowViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
    val rootAvailable by model.rootAvailable.collectAsStateWithLifecycle()
    val useRoot = state.preferences["call_recording_use_root"] as? Boolean ?: false
    val spec = remember { PreferenceSpec("call_recording_use_root", PreferenceSource.MEDIA, "", "", null, PreferenceKind.SWITCH) }
    LaunchedEffect(Unit) { if (rootAvailable == null) model.checkRoot() }
    ManagerDetailScaffold(stringResource(R.string.call_recording_title), false, onBack) {
        item("modes") { ManagerGroupCard {
            GlassPicker(
                title = stringResource(R.string.call_recording_title),
                items = listOf(stringResource(R.string.manager_non_root_mode), stringResource(R.string.manager_root_mode)),
                selectedIndex = if (useRoot) 1 else 0,
                onSelectedIndexChange = { index ->
                    model.selectRecordingRootMode(index == 1)
                },
                summary = when (rootAvailable) {
                    null -> stringResource(R.string.manager_root_checking)
                    false -> stringResource(R.string.manager_root_unavailable)
                    true -> null
                },
            )
        } }
    }
}

@Composable
internal fun ManagerRecordingsScreen(onBack: () -> Unit, onNavigate: (ManagerRoute) -> Unit, contact: String? = null) {
    val storageGranted = rememberManagerStorageAccess()
    val context = LocalContext.current
    val resources = LocalResources.current
    val model: ManagerWorkflowViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
    val state by model.recordings.collectAsStateWithLifecycle()
    val busy by model.recordingOperation.collectAsStateWithLifecycle()
    var grouped by rememberSaveable { mutableStateOf(false) }
    var selectionMode by rememberSaveable { mutableStateOf(false) }
    var selectedPaths by rememberSaveable { mutableStateOf(setOf<String>()) }
    var sort by rememberSaveable { mutableStateOf(RecordingSort.DATE) }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    var deletingSnapshot by remember { mutableStateOf<Set<String>>(emptySet()) }
    var deleteConfirmed by remember { mutableStateOf(false) }
    LaunchedEffect(model, storageGranted) { if (storageGranted) model.loadRecordings() }
    val recordings = state.content.orEmpty().filter { contact == null || it.contactName == contact }
    val visible = when (sort) {
        RecordingSort.DATE -> recordings.sortedByDescending { it.date }
        RecordingSort.NAME -> recordings.sortedBy { it.file.name.lowercase() }
        RecordingSort.DURATION -> recordings.sortedByDescending { it.duration }
        RecordingSort.CONTACT -> recordings.sortedWith(compareBy<ManagerRecording> { it.contactName.lowercase() }.thenByDescending { it.date })
    }
    LaunchedEffect(recordings) { selectedPaths = selectedPaths.intersect(recordings.map { it.file.absolutePath }.toSet()) }
    val pageTitle = contact ?: stringResource(R.string.manager_recordings)
    ManagerDetailScaffold(pageTitle, false, onBack,
        fixedContent = if (!storageGranted) ({ ManagerStoragePermissionRow() }) else null,
        isRefreshing = state.refreshing, refreshEnabled = !busy, onRefresh = if (storageGranted) ({ model.loadRecordings(true); Unit }) else null,
        pageState = when {
            !storageGranted -> HyperPageStateKind.Empty
            state.content == null && state.error != null -> HyperPageStateKind.Error
            state.content == null -> HyperPageStateKind.Loading
            visible.isEmpty() -> HyperPageStateKind.Empty
            else -> HyperPageStateKind.Content
        },
        stateTitle = stringResource(when {
            !storageGranted -> R.string.storage_permission
            state.error != null && state.content == null -> R.string.manager_load_failed
            state.content == null -> R.string.manager_loading
            else -> R.string.manager_empty
        }),
        stateMessage = state.error.orEmpty(), onRetry = { model.loadRecordings() },
        actions = {
            if (visible.isNotEmpty()) {
                if (selectedPaths.isNotEmpty()) {
                    GlassIconButton(onClick = {
                        val uris = ArrayList(selectedPaths.map { FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", File(it)) })
                        context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND_MULTIPLE).setType("audio/*")
                            .putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION), resources.getString(R.string.share)))
                    }) { top.yukonga.miuix.kmp.basic.Icon(rememberSymbolPainter(MiuixIcons.Symbol.Share), stringResource(R.string.share), Modifier.size(28.dp)) }
                }
                GlassIconButton(onClick = { deletingSnapshot = if (selectedPaths.isEmpty()) visible.map { it.file.absolutePath }.toSet() else selectedPaths; confirmDelete = true }) {
                    top.yukonga.miuix.kmp.basic.Icon(rememberSymbolPainter(MiuixIcons.Symbol.Delete), stringResource(R.string.delete), Modifier.size(28.dp))
                }
                val items = RecordingSort.entries.map { mode -> top.yukonga.miuix.kmp.basic.DropdownItem(
                    resources.getString(when (mode) {
                        RecordingSort.DATE -> R.string.manager_sort_date
                        RecordingSort.NAME -> R.string.manager_sort_name
                        RecordingSort.DURATION -> R.string.manager_sort_duration
                        RecordingSort.CONTACT -> R.string.manager_sort_contact
                    }), selected = mode == sort, onClick = { sort = mode })
                } + listOf(
                    top.yukonga.miuix.kmp.basic.DropdownItem(stringResource(R.string.manager_select_recordings), selected = selectionMode, onClick = { selectionMode = !selectionMode; selectedPaths = emptySet() }),
                    top.yukonga.miuix.kmp.basic.DropdownItem(stringResource(R.string.manager_select_all), onClick = { selectionMode = true; selectedPaths = visible.map { it.file.absolutePath }.toSet() }),
                ) + if (contact == null) listOf(top.yukonga.miuix.kmp.basic.DropdownItem(stringResource(R.string.manager_group_by_contact), selected = grouped, onClick = { grouped = !grouped })) else emptyList()
                GlassMenu(entries = listOf(top.yukonga.miuix.kmp.basic.DropdownEntry(items))) {
                    top.yukonga.miuix.kmp.basic.Icon(rememberSymbolPainter(MiuixIcons.Symbol.More), stringResource(R.string.manager_sort), Modifier.size(28.dp))
                }
            }
        },
    ) {
        if (grouped && !selectionMode) {
            managerGroupedCardItems("recording-contacts", visible.groupBy { it.contactName }.map { (name, items) ->
                ManagerCardItem(name) { ArrowPreference(name, summary = resources.getQuantityString(R.plurals.manager_recording_count, items.size, items.size),
                    onClick = { onNavigate(ManagerRoute.RecordingContact(name)) }) }
            })
        } else managerGroupedCardItems("recordings", visible.map { recording ->
            ManagerCardItem(recording.file.absolutePath) {
                val summary = stringResource(R.string.manager_recording_summary, recording.formattedDuration, recording.formattedSize,
                    java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.SHORT, java.text.DateFormat.SHORT).format(java.util.Date(recording.date)))
                if (selectionMode) top.yukonga.miuix.kmp.preference.CheckboxPreference(
                    checked = recording.file.absolutePath in selectedPaths,
                    onCheckedChange = { checked -> selectedPaths = if (checked) selectedPaths + recording.file.absolutePath else selectedPaths - recording.file.absolutePath },
                    title = recording.contactName, summary = summary,                 ) else ArrowPreference(recording.contactName, summary = summary, onClick = {
                    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", recording.file)
                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(uri, "audio/*").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)) }
                        .onFailure { ManagerSnackbarEvents.tryShow(resources.getString(R.string.manager_operation_failed, it.message.orEmpty())) }
                })
            }
        })
    }
    ManagerOperationHost(model.recordingProgress)
    LaunchedEffect(state.error) { if (state.content != null) state.error?.let(ManagerSnackbarEvents::tryShow) }
    HyperDialog(show = confirmDelete, title = stringResource(R.string.delete),
        summary = stringResource(R.string.manager_delete_recordings_confirm, deletingSnapshot.size),
        onDismissRequest = { confirmDelete = false }, onDismissFinished = {
            if (deleteConfirmed) model.deleteRecordings(deletingSnapshot)
            deleteConfirmed = false
        }) {
        ManagerDialogActions({ confirmDelete = false }, stringResource(R.string.delete), destructive = true) {
            deleteConfirmed = true
            confirmDelete = false
        }
    }
}

private enum class RecordingSort { DATE, NAME, DURATION, CONTACT }

@Composable
internal fun ManagerThemeManagerScreen(state: ManagerUiState, onBack: () -> Unit, onNavigate: (ManagerRoute) -> Unit) {
    val storageGranted = rememberManagerStorageAccess()
    val context = LocalContext.current
    val resources = LocalResources.current
    val model: ManagerFileWorkflowViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
    val loaded by model.themes.collectAsStateWithLifecycle()
    val importing by model.busy.collectAsStateWithLifecycle()
    val created by model.created.collectAsStateWithLifecycle()
    val themes = loaded.content
    val error = loaded.error
    val refreshing = loaded.refreshing
    var creating by remember { mutableStateOf(false) }
    var importUri by remember { mutableStateOf<Uri?>(null) }
    var showImport by remember { mutableStateOf(false) }
    var pendingAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    LaunchedEffect(storageGranted) { if (storageGranted) model.loadThemes() }
    LaunchedEffect(created, importing) { if (!importing) created?.let { model.consumeCreated(); onNavigate(ManagerRoute.ThemeEditor(it)) } }
    val importTheme = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { importUri = it; showImport = it != null }
    ManagerDetailScaffold(stringResource(R.string.theme_manager), false, onBack,
        fixedContent = if (!storageGranted) ({ ManagerStoragePermissionRow() }) else null,
        isRefreshing = refreshing, refreshEnabled = !importing, onRefresh = if (storageGranted) ({ model.loadThemes(true); Unit }) else null,
        pageState = if (!storageGranted) HyperPageStateKind.Empty else if (themes != null) HyperPageStateKind.Content else if (error == null) HyperPageStateKind.Loading else HyperPageStateKind.Error,
        stateTitle = stringResource(when {
            !storageGranted -> R.string.storage_permission
            themes == null && error != null -> R.string.manager_load_failed
            else -> R.string.manager_loading
        }),
        stateMessage = error.orEmpty(), onRetry = { model.loadThemes() },
    ) {
        item("actions") { ManagerGroupCard {
            ArrowPreference(stringResource(R.string.create_new_theme), onClick = { creating = true })
            ArrowPreference(stringResource(R.string.import_theme), onClick = { importTheme.launch(arrayOf("application/zip")) })
        } }
        managerGroupedCardItems("themes", buildList {
            add(ManagerCardItem("default") {
                ArrowPreference(stringResource(R.string.manager_default_theme), summary = if (state.preferences["folder_theme"] == null) stringResource(R.string.manager_selected) else null,
                    onClick = model::selectDefault)
            })
            themes.orEmpty().forEach { folder -> add(ManagerCardItem(folder.name) {
                ArrowPreference(folder.name, summary = if (state.preferences["folder_theme"] == folder.name) stringResource(R.string.manager_selected) else null,
                    onClick = { onNavigate(ManagerRoute.ThemeEditor(folder.name)) })
            }) }
        })
    }
    ManagerTextInputDialog(
        show = creating, title = stringResource(R.string.new_theme_name), initialValue = "",
        onDismiss = { creating = false }, maxLength = 64,
        validate = { name ->
            if (!validThemeName(name) || themes.orEmpty().any { it.name == name.trim() })
                resources.getString(R.string.manager_theme_name_invalid) else null
        },
        onConfirm = { name -> creating = false; pendingAction = { model.createTheme(name) } },
        onDismissFinished = { val action = pendingAction; pendingAction = null; action?.invoke() },
    )
    LaunchedEffect(error) { if (themes != null) error?.let(ManagerSnackbarEvents::tryShow) }
    HyperDialog(show = showImport, title = stringResource(R.string.import_theme), summary = stringResource(R.string.manager_theme_import_confirm), onDismissRequest = { showImport = false },
        onDismissFinished = { importUri = null; val action = pendingAction; pendingAction = null; action?.invoke() }) {
        ManagerDialogActions({ showImport = false }, stringResource(R.string.manager_import)) {
            val uri = importUri ?: return@ManagerDialogActions
            showImport = false
            pendingAction = { model.importTheme(uri) }
        }
    }
    ManagerOperationHost(model.operation)
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
internal fun ManagerThemeEditorScreen(folderName: String, onBack: () -> Unit) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val model: ManagerFileWorkflowViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
    val editors by model.editors.collectAsStateWithLifecycle()
    val loaded = editors[folderName] ?: ManagerLoadState()
    val template by model.template.collectAsStateWithLifecycle()
    val dark = LocalManagerDarkMode.current
    val editorLabel = stringResource(R.string.manager_css_editor_label)
    val editorBackground = "#%06x".format(MiuixTheme.colorScheme.surface.toArgb() and 0xffffff)
    val editorText = "#%06x".format(MiuixTheme.colorScheme.onSurface.toArgb() and 0xffffff)
    var rendererFailed by remember { mutableStateOf(false) }
    var rendererGeneration by remember { androidx.compose.runtime.mutableIntStateOf(0) }
    val css = loaded.content
    val error = loaded.error
    val busy by model.busy.collectAsStateWithLifecycle()
    var webView by remember { mutableStateOf<WebView?>(null) }
    var confirmClear by remember { mutableStateOf(false) }
    var imageUri by remember { mutableStateOf<Uri?>(null) }
    var imagePrompt by remember { mutableStateOf(false) }
    var importAfterDismiss by remember { mutableStateOf<(() -> Unit)?>(null) }
    val importImage = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { imageUri = it; imagePrompt = it != null }
    LaunchedEffect(folderName) { model.loadEditor(folderName) }
    fun save(apply: Boolean = false) {
        if (busy) return
        webView?.evaluateJavascript("getTextareaContent();") { encoded ->
            try {
                val decoded = JSONObject("{\"value\":$encoded}").getString("value")
                model.saveEditor(folderName, decoded, apply)
            } catch (failure: Exception) {
                ManagerSnackbarEvents.tryShow(resources.getString(R.string.manager_operation_failed, failure.message.orEmpty()))
            }
        }
    }
    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        uri?.let { model.exportTheme(folderName, it) }
    }
    ManagerDetailScaffold(folderName, false, onBack, contentMaxWidth = null,
        pageState = if (rendererFailed) HyperPageStateKind.Error else if (css != null && template != null) HyperPageStateKind.Content else if (error == null) HyperPageStateKind.Loading else HyperPageStateKind.Error,
        stateMessage = if (rendererFailed) stringResource(R.string.manager_editor_renderer_failed) else error.orEmpty(),
        onRetry = { rendererFailed = false; rendererGeneration++; model.loadEditor(folderName) },
        actions = {
            if (webView != null) {
                GlassIconButton(onClick = { save() }) {
                    top.yukonga.miuix.kmp.basic.Icon(rememberSymbolPainter(MiuixIcons.Symbol.Ok), stringResource(R.string.manager_save), Modifier.size(28.dp))
                }
                GlassMenu(entries = listOf(top.yukonga.miuix.kmp.basic.DropdownEntry(listOf(
                    top.yukonga.miuix.kmp.basic.DropdownItem(stringResource(R.string.import_image), onClick = { importImage.launch(arrayOf("image/*")) }),
                    top.yukonga.miuix.kmp.basic.DropdownItem(stringResource(R.string.manager_apply), onClick = { save(true) }),
                    top.yukonga.miuix.kmp.basic.DropdownItem(stringResource(R.string.clear), onClick = { confirmClear = true }),
                    top.yukonga.miuix.kmp.basic.DropdownItem(stringResource(R.string.export_as_zip), onClick = { export.launch("$folderName.zip") }),
                )))) { top.yukonga.miuix.kmp.basic.Icon(rememberSymbolPainter(MiuixIcons.Symbol.More), stringResource(R.string.manager_more), Modifier.size(28.dp)) }
            }
        },
    ) {
        css?.let { initial -> item("editor", contentType = PageStart.Viewport) {
            androidx.compose.runtime.key(rendererGeneration) { AndroidView(
                modifier = Modifier.fillParentMaxSize(),
                factory = { activityContext ->
                    WebView(activityContext).apply {
                        // Chromium forces a zero CSS layout height for WRAP_CONTENT,
                        // even when Compose measures the native view to fill its parent.
                        layoutParams = android.view.ViewGroup.LayoutParams(
                            android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                            android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                        )
                        settings.javaScriptEnabled = true
                        settings.allowContentAccess = false
                        settings.allowFileAccess = false
                        settings.domStorageEnabled = false
                        webViewClient = ManagerEditorAssets(activityContext) { view ->
                            if (webView === view) webView = null
                            rendererFailed = true
                        }
                        addJavascriptInterface(ManagerEditorBridge { model.updateDraft(folderName, it) }, "ManagerEditor")
                        webChromeClient = WebChromeClient()
                        val escaped = android.text.TextUtils.htmlEncode(model.editorContent(folderName, initial))
                        loadDataWithBaseURL(MANAGER_EDITOR_BASE_URL, requireNotNull(template)
                            .replace("{{theme}}", if (dark) "dark" else "light")
                            .replace("{{editorBackground}}", editorBackground).replace("{{editorText}}", editorText)
                            .replace("{{editorLabel}}", android.text.TextUtils.htmlEncode(editorLabel))
                            .replace("{{content}}", escaped), "text/html", "UTF-8", null)
                        webView = this
                    }
                },
                update = { view -> view.evaluateJavascript("document.documentElement.dataset.theme = '${if (dark) "dark" else "light"}'; document.documentElement.style.setProperty('--editor-background', '$editorBackground'); document.documentElement.style.setProperty('--editor-text', '$editorText');", null) },
                onRelease = { view -> if (webView === view) webView = null; view.stopLoading(); view.destroy() },
            ) }
        } }
    }
    ManagerOperationHost(model.operation)
    ManagerTextInputDialog(show = imagePrompt, title = stringResource(R.string.enter_image_file_name), initialValue = "image.png", summary = stringResource(R.string.manager_import_image_summary), confirmText = stringResource(R.string.manager_import),
        onDismiss = { imagePrompt = false }, validate = { name ->
            if (validThemeName(name) && name.endsWith(".png", ignoreCase = true)) null else resources.getString(R.string.error_image_name)
        }, onConfirm = { name ->
            imageUri?.let { uri -> importAfterDismiss = { model.importImage(folderName, name, uri) } }
            imagePrompt = false
        }, onDismissFinished = { imageUri = null; val action = importAfterDismiss; importAfterDismiss = null; action?.invoke() })
    HyperDialog(show = confirmClear, title = stringResource(R.string.clear), summary = stringResource(R.string.manager_clear_editor_confirm), onDismissRequest = { confirmClear = false }) {
        ManagerDialogActions({ confirmClear = false }, stringResource(R.string.clear), destructive = true) {
            webView?.evaluateJavascript("document.getElementById('code').value = ''; document.getElementById('code').dispatchEvent(new Event('input', {bubbles:true}));", null)
            model.updateDraft(folderName, "")
            confirmClear = false
        }
    }
}

private class ManagerEditorBridge(private val onChanged: (String) -> Unit) {
    private val main = android.os.Handler(android.os.Looper.getMainLooper())
    @android.webkit.JavascriptInterface
    fun changed(css: String) { main.post { onChanged(css) } }
}

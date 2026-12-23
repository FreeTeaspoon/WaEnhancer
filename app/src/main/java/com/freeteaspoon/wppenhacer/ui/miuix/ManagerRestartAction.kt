package com.freeteaspoon.wppenhacer.ui.miuix

import dev.hyperkit.ui.HyperDialog
import android.app.Application
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.freeteaspoon.wppenhacer.App
import com.freeteaspoon.wppenhacer.R
import com.freeteaspoon.wppenhacer.utils.WhatsAppContactPickerLauncher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Refresh
import top.yukonga.miuix.kmp.symbol.rememberSymbolPainter

internal class ManagerInstalledApps(app: Application) : AndroidViewModel(app) {
    private val _packages = MutableStateFlow<List<String>>(emptyList())
    val packages = _packages.asStateFlow()
    fun refresh() = viewModelScope.launch {
        _packages.value = withContext(Dispatchers.IO) {
            WhatsAppContactPickerLauncher.getInstalledWhatsAppPackages(getApplication())
        }
    }
    fun restart(packages: List<String>) {
        packages.forEach { (getApplication<Application>() as App).restartApp(it) }
    }
}

@Composable
internal fun ManagerRestartAction() {
    val model: ManagerInstalledApps = androidx.lifecycle.viewmodel.compose.viewModel()
    val packages by model.packages.collectAsStateWithLifecycle()
    var show by remember { mutableStateOf(false) }
    var affected by remember { mutableStateOf<List<String>>(emptyList()) }
    var confirmed by remember { mutableStateOf(false) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { model.refresh() }
    if (packages.isNotEmpty()) {
        GlassIconButton(onClick = { affected = packages; show = true }) {
            Icon(
                painter = rememberSymbolPainter(MiuixIcons.Symbol.Refresh),
                contentDescription = stringResource(R.string.manager_restart_apps),
                modifier = Modifier.size(28.dp),
            )
        }
    }
    HyperDialog(
        show = show,
        title = stringResource(R.string.manager_restart_apps),
        summary = stringResource(
            R.string.manager_restart_confirm,
            affected.joinToString(", ") { WhatsAppContactPickerLauncher.getPackageLabel(it) },
        ),
        onDismissRequest = { show = false },
        onDismissFinished = {
            if (confirmed) model.restart(affected)
            confirmed = false
            affected = emptyList()
        },
    ) {
        ManagerDialogActions(
            onCancel = { show = false },
            confirmText = stringResource(R.string.manager_restart),
        ) {
            if (!confirmed) {
                confirmed = true
                show = false
            }
        }
    }
}

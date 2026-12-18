package com.freeteaspoon.wppenhacer.ui.miuix

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.preference.PreferenceManager
import com.freeteaspoon.wppenhacer.R
import com.freeteaspoon.wppenhacer.activities.CrashReportActivity
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SnackbarHost
import top.yukonga.miuix.kmp.basic.SnackbarHostState
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Copy
import top.yukonga.miuix.kmp.icon.symbol.Share
import top.yukonga.miuix.kmp.symbol.rememberSymbolPainter

class MiuixCrashReportActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val info = intent.getStringExtra(CrashReportActivity.EXTRA_CRASH_INFO).orEmpty()
        val trace = intent.getStringExtra(CrashReportActivity.EXTRA_CRASH_TRACE).orEmpty()
        val report = "$info\n\n$trace"
        val appearance = ManagerAppearanceSettings.from(PreferenceManager.getDefaultSharedPreferences(this).all)
        setContent {
            val host = remember { SnackbarHostState() }
            val scope = rememberCoroutineScope()
            ManagerTheme(appearance) {
                Scaffold(snackbarHost = { SnackbarHost(state = host) }) { _ ->
                    ManagerDetailScaffold(
                        title = getString(R.string.manager_crash_report),
                        wide = false,
                        onBack = ::finish,
                        actions = {
                            GlassIconButton(
                                onClick = {
                                    startActivity(
                                        Intent.createChooser(
                                            Intent(Intent.ACTION_SEND)
                                                .setType("text/plain")
                                                .putExtra(Intent.EXTRA_TEXT, report),
                                            getString(R.string.share),
                                        ),
                                    )
                                },
                            ) {
                                Icon(
                                    painter = rememberSymbolPainter(MiuixIcons.Symbol.Share),
                                    contentDescription = getString(R.string.share),
                                    modifier = Modifier.size(28.dp),
                                )
                            }
                        },
                    ) {
                        item("summary") {
                            ManagerGroupCard {
                                BasicComponent(title = getString(R.string.manager_crash_summary))
                            }
                        }
                        item("actions") {
                            ManagerGroupCard {
                                BasicComponent(
                                    title = getString(R.string.copy),
                                    endActions = {
                                        Icon(
                                            painter = rememberSymbolPainter(MiuixIcons.Symbol.Copy),
                                            contentDescription = null,
                                        )
                                    },
                                    onClick = {
                                        getSystemService(ClipboardManager::class.java)
                                            .setPrimaryClip(ClipData.newPlainText(getString(R.string.manager_crash_report), report))
                                        scope.launch { host.showSnackbar(getString(R.string.manager_copied)) }
                                    },
                                )
                            }
                        }
                        item("report") {
                            ManagerGroupCard {
                                SelectionContainer {
                                    Text(report, modifier = Modifier.padding(16.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

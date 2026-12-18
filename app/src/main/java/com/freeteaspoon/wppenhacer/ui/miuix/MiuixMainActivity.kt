package com.freeteaspoon.wppenhacer.ui.miuix

import android.app.UiModeManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.preference.PreferenceManager
import com.freeteaspoon.wppenhacer.App
import com.freeteaspoon.wppenhacer.R
import java.io.File
import top.yukonga.miuix.kmp.basic.SnackbarHostState

class MiuixMainActivity : ComponentActivity() {
    private val viewModel: ManagerViewModel by viewModels()
    private val snackbarHostState = SnackbarHostState()

    override fun onCreate(savedInstanceState: Bundle?) {
        App.changeLanguage(this)
        super.onCreate(savedInstanceState)
        initializeLegacyDefaults()
        File(getExternalFilesDir(null), ".nomedia").delete()
        setContent {
            val state by viewModel.state.collectAsStateWithLifecycle()
            LaunchedEffect(state.appearance.themeMode) {
                getSystemService(UiModeManager::class.java)?.setApplicationNightMode(
                    when (state.appearance.themeMode) {
                        ManagerThemeMode.SYSTEM -> UiModeManager.MODE_NIGHT_AUTO
                        ManagerThemeMode.LIGHT -> UiModeManager.MODE_NIGHT_NO
                        ManagerThemeMode.DARK -> UiModeManager.MODE_NIGHT_YES
                    },
                )
            }
            WaEnhancerManagerApp(
                viewModel = viewModel,
                snackbarHostState = snackbarHostState,
            )
        }
    }

    private fun initializeLegacyDefaults() {
        listOf(
            R.xml.preference_general_home,
            R.xml.preference_general_homescreen,
            R.xml.preference_general_conversation,
            R.xml.fragment_general,
            R.xml.fragment_privacy,
            R.xml.fragment_media,
            R.xml.fragment_customization,
        ).forEach { PreferenceManager.setDefaultValues(this, it, false) }
    }
}

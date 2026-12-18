/*
 * Home status card adapted from CC Declutter's ModuleStatusCard and Ujhhgtg/WeKit's HomePager.
 * Status vector glyphs from Google Material Design Icons (Apache-2.0); GPL-3.0-or-later.
 */
package com.freeteaspoon.wppenhacer.ui.miuix

import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.freeteaspoon.wppenhacer.BuildConfig
import com.freeteaspoon.wppenhacer.R
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType

@Composable
internal fun WeKitStyleHomeDashboard(
    moduleActive: Boolean,
    enabledCount: Int,
    totalCount: Int,
    whatsappVersion: String?,
    businessVersion: String?,
    onOpenFeatures: () -> Unit,
) {
    val isDark = LocalManagerDarkMode.current
    val whatsappLabel = stringResource(R.string.manager_whatsapp)
    val businessLabel = stringResource(R.string.manager_whatsapp_business)
    val hookedApps = buildList {
        whatsappVersion?.takeIf(String::isNotBlank)?.let { add("$whatsappLabel $it") }
        businessVersion?.takeIf(String::isNotBlank)?.let { add("$businessLabel $it") }
    }
    val statusDetail = when {
        hookedApps.isNotEmpty() -> stringResource(R.string.manager_module_hooked_in, hookedApps.joinToString(", "))
        moduleActive -> "v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})"
        else -> stringResource(R.string.manager_module_no_report)
    }

    Column(
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        ModuleStatusHeroCard(
            active = moduleActive,
            isDark = isDark,
            detail = statusDetail,
            onClick = onOpenFeatures,
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            CountCard(
                modifier = Modifier.weight(1f),
                label = stringResource(R.string.manager_enabled_features),
                value = enabledCount.toString(),
                onClick = onOpenFeatures,
            )
            CountCard(
                modifier = Modifier.weight(1f),
                label = stringResource(R.string.manager_all_features),
                value = totalCount.toString(),
                onClick = onOpenFeatures,
            )
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 16.dp,
            insideMargin = PaddingValues(0.dp),
            pressFeedbackType = PressFeedbackType.None,
        ) {
            Column(Modifier.fillMaxWidth().padding(16.dp)) {
                HomeInfoText(stringResource(R.string.manager_module_version), "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
                HomeInfoText(stringResource(R.string.manager_device_model), "${Build.MANUFACTURER} ${Build.MODEL}")
                HomeInfoText(stringResource(R.string.manager_android_version), "${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
                HomeInfoText(
                    stringResource(R.string.manager_whatsapp),
                    whatsappVersion ?: stringResource(R.string.manager_not_running),
                )
                HomeInfoText(
                    stringResource(R.string.manager_whatsapp_business),
                    businessVersion ?: stringResource(R.string.manager_not_running),
                    bottomPadding = 0.dp,
                )
            }
        }
    }
}

@Composable
private fun ModuleStatusHeroCard(
    active: Boolean,
    isDark: Boolean,
    detail: String,
    onClick: () -> Unit,
) {
    val containerColor = if (active) {
        when {
            MiuixTheme.isDynamicColor -> MiuixTheme.colorScheme.secondaryContainer
            isDark -> Color(0xFF1A3825)
            else -> Color(0xFFDFFAE4)
        }
    } else {
        MiuixTheme.colorScheme.surfaceContainer
    }
    val iconRes = if (active) R.drawable.ic_status_success else R.drawable.ic_status_unknown
    val iconTint = if (active) {
        Color(0xFF36D167)
    } else {
        MiuixTheme.colorScheme.onSurfaceVariantSummary.copy(alpha = 0.45f)
    }
    val title = stringResource(if (active) R.string.manager_module_active else R.string.manager_module_unknown)
    val summary = stringResource(if (active) R.string.manager_module_active_summary else R.string.manager_module_unknown_summary)

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.defaultColors(color = containerColor),
        cornerRadius = 16.dp,
        insideMargin = PaddingValues(0.dp),
        showIndication = true,
        pressFeedbackType = PressFeedbackType.Tilt,
        onClick = onClick,
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .offset(x = 50.dp, y = 38.dp),
                contentAlignment = Alignment.BottomEnd,
            ) {
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(170.dp),
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
            ) {
                Text(
                    text = title,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MiuixTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = summary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.8f),
                )
                Spacer(Modifier.height(36.dp))
                Text(
                    text = detail,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.8f),
                )
            }
        }
    }
}

@Composable
private fun CountCard(modifier: Modifier, label: String, value: String, onClick: () -> Unit) {
    Card(
        modifier = modifier,
        cornerRadius = 16.dp,
        insideMargin = PaddingValues(16.dp),
        showIndication = true,
        pressFeedbackType = PressFeedbackType.Tilt,
        onClick = onClick,
    ) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.Start) {
            Text(
                text = label,
                fontWeight = FontWeight.Medium,
                fontSize = 15.sp,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
            Text(
                text = value,
                fontSize = 26.sp,
                fontWeight = FontWeight.SemiBold,
                color = MiuixTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun HomeInfoText(title: String, content: String, bottomPadding: Dp = 24.dp) {
    Text(title, fontSize = 16.sp, fontWeight = FontWeight.Medium)
    Text(
        text = content,
        fontSize = 14.sp,
        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        modifier = Modifier.padding(top = 2.dp, bottom = bottomPadding),
    )
}

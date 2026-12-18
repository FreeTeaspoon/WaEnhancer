/* Shared page geometry follows HyperLPA e613bb84, GPL-3.0. */
package com.freeteaspoon.wppenhacer.ui.miuix

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.freeteaspoon.wppenhacer.R
import top.yukonga.miuix.kmp.basic.*
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Notes
import top.yukonga.miuix.kmp.icon.symbol.Refresh
import top.yukonga.miuix.kmp.symbol.rememberSymbolPainter
import top.yukonga.miuix.kmp.theme.MiuixTheme

internal enum class ManagerPageStateKind { LOADING, EMPTY, ERROR, CONTENT }

@Composable
internal fun ManagerPageStateHost(
    state: ManagerPageStateKind,
    title: String,
    message: String = "",
    modifier: Modifier = Modifier,
    stateModifier: Modifier = Modifier,
    actionText: String? = null,
    onAction: (() -> Unit)? = null,
    onRetry: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    AnimatedContent(
        targetState = state,
        modifier = modifier,
        transitionSpec = { (fadeIn(tween(150)) togetherWith fadeOut(tween(120))).using(null) },
        label = "manager-page-state",
    ) { target ->
        if (target == ManagerPageStateKind.CONTENT) {
            Box(Modifier.fillMaxSize()) { content() }
        } else {
            val resolvedActionText = when {
                target == ManagerPageStateKind.ERROR && onRetry != null -> stringResource(R.string.manager_try_again)
                target == ManagerPageStateKind.EMPTY && actionText != null && onAction != null -> actionText
                else -> null
            }
            val resolvedOnAction = when {
                target == ManagerPageStateKind.ERROR && onRetry != null -> onRetry
                target == ManagerPageStateKind.EMPTY && actionText != null && onAction != null -> onAction
                else -> null
            }
            Box(
                Modifier
                    .fillMaxSize()
                    .then(stateModifier)
                    .padding(horizontal = 28.dp, vertical = if (target == ManagerPageStateKind.LOADING) 56.dp else 0.dp),
                contentAlignment = BiasAlignment(0f, -0.12f),
            ) {
                Column(Modifier.widthIn(max = 320.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Column(
                        Modifier.semantics(mergeDescendants = true) {
                            contentDescription = listOf(title, message).filter(String::isNotBlank).joinToString(". ")
                        },
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        if (target == ManagerPageStateKind.LOADING) {
                            InfiniteProgressIndicator(size = 20.dp)
                            Spacer(Modifier.height(10.dp))
                            Text(
                                title,
                                style = MiuixTheme.textStyles.body1,
                                fontWeight = FontWeight.Normal,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                textAlign = TextAlign.Center,
                            )
                        } else {
                            Icon(
                                painter = rememberSymbolPainter(
                                    if (target == ManagerPageStateKind.EMPTY) MiuixIcons.Symbol.Notes else MiuixIcons.Symbol.Refresh,
                                ),
                                contentDescription = null,
                                modifier = Modifier.size(36.dp),
                                tint = MiuixTheme.colorScheme.onSurfaceVariantSummary.copy(alpha = 0.7f),
                            )
                            Spacer(Modifier.height(18.dp))
                            Text(
                                title,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium,
                                color = MiuixTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                            )
                            if (message.isNotBlank()) {
                                Spacer(Modifier.height(7.dp))
                                Text(
                                    message,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Normal,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    }
                    if (resolvedActionText != null && resolvedOnAction != null) {
                        Spacer(Modifier.height(10.dp))
                        TextButton(
                            resolvedActionText,
                            resolvedOnAction,
                            colors = ButtonDefaults.textButtonColors(
                                color = Color.Transparent,
                                disabledColor = Color.Transparent,
                                textColor = MiuixTheme.colorScheme.primary,
                            ),
                            insideMargin = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                            textStyle = MiuixTheme.textStyles.footnote1.copy(fontSize = 13.sp, fontWeight = FontWeight.Normal),
                        )
                    }
                }
            }
        }
    }
}

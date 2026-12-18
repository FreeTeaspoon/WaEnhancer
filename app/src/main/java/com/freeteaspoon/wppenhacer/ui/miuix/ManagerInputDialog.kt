/* Dialog pattern adapted from HyperLPA e613bb84, GPL-3.0. */
package com.freeteaspoon.wppenhacer.ui.miuix

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.*
import androidx.compose.ui.unit.dp
import com.freeteaspoon.wppenhacer.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.*
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.glass.GlassTextField
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun ManagerDialogActions(
    onCancel: () -> Unit,
    confirmText: String = stringResource(R.string.manager_save),
    confirmEnabled: Boolean = true,
    destructive: Boolean = false,
    onConfirm: () -> Unit,
) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        GlassAction(
            text = stringResource(android.R.string.cancel),
            onClick = onCancel,
            modifier = Modifier.weight(1f),
        )
        GlassAction(
            text = confirmText,
            onClick = onConfirm,
            modifier = Modifier.weight(1f),
            enabled = confirmEnabled,
            role = if (destructive) GlassDialogButtonRole.Destructive else GlassDialogButtonRole.Primary,
        )
    }
}

@Suppress("DEPRECATION")
@Composable
internal fun ManagerTextInputDialog(
    show: Boolean,
    title: String,
    initialValue: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
    summary: String? = null,
    placeholder: String = "",
    maxLength: Int = 256,
    keyboardType: KeyboardType = KeyboardType.Text,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    inputFilter: (String) -> String = { it },
    allowBlank: Boolean = false,
    validate: (String) -> String? = { null },
    onDismissFinished: (() -> Unit)? = null,
    suffix: String? = null,
    confirmText: String = stringResource(R.string.manager_save),
    singleLine: Boolean = true,
    validateAsync: ((String) -> String?)? = null,
) {
    Os4Dialog(
        show = show,
        title = title,
        summary = summary,
        onDismissRequest = onDismiss,
        onDismissFinished = onDismissFinished,
    ) {
        val imeFeedback = LocalHapticFeedback.current
        var value by remember { mutableStateOf(TextFieldValue(initialValue, TextRange(initialValue.length))) }
        var submitted by remember(show) { mutableStateOf(false) }
        val focus = remember { FocusRequester() }
        val keyboard = LocalSoftwareKeyboardController.current
        LaunchedEffect(show) {
            if (show) {
                focus.requestFocus()
                keyboard?.show()
            }
        }
        var checkedDraft by remember { mutableStateOf<String?>(null) }
        var asyncError by remember { mutableStateOf<String?>(null) }
        LaunchedEffect(value.text) {
            if (validateAsync != null) {
                delay(150)
                asyncError = withContext(Dispatchers.IO) { validateAsync(value.text) }
                checkedDraft = value.text
            }
        }
        val error = validate(value.text) ?: asyncError.takeIf { checkedDraft == value.text }
        val valid = !submitted && error == null && (allowBlank || value.text.isNotBlank()) && (validateAsync == null || checkedDraft == value.text)
        fun submit(issueHaptic: Boolean) {
            if (!show || !valid) return
            submitted = true
            if (issueHaptic) imeFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
            onConfirm(value.text)
        }
        GlassTextField(
            value = value,
            onValueChange = { input ->
                val filtered = inputFilter(input.text)
                if (filtered.length <= maxLength) {
                    value = if (filtered == input.text) input
                    else TextFieldValue(filtered, TextRange(filtered.length))
                }
            },
            label = placeholder,
            useLabelAsPlaceholder = placeholder.isNotEmpty(),
            singleLine = singleLine,
            modifier = Modifier.fillMaxWidth().focusRequester(focus),
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { submit(issueHaptic = true) }),
            visualTransformation = visualTransformation,
            trailingIcon = suffix?.let { text ->
                { Text(text, Modifier.padding(horizontal = 16.dp), color = MiuixTheme.colorScheme.onSurfaceVariantActions) }
            },
        )
        if (error != null) {
            Text(
                error,
                color = MiuixTheme.colorScheme.error,
                style = MiuixTheme.textStyles.footnote1,
                modifier = Modifier
                    .padding(top = 8.dp)
                    .semantics {
                        this.error(error)
                        liveRegion = LiveRegionMode.Polite
                    },
            )
        }
        Spacer(Modifier.height(12.dp))
        ManagerDialogActions(onDismiss, confirmText, valid) { submit(issueHaptic = false) }
    }
}

package com.moo.beans.ui.wizard.steps

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import beans.composeapp.generated.resources.Res
import beans.composeapp.generated.resources.totals_name_edit
import beans.composeapp.generated.resources.totals_name_placeholder
import beans.composeapp.generated.resources.totals_share_button
import com.moo.beans.data.WizardStep
import com.moo.beans.ui.Capturable
import com.moo.beans.ui.ScreenshotObserver
import com.moo.beans.ui.rememberCaptureController
import com.moo.beans.ui.rememberLauncherShare
import com.moo.beans.ui.wizard.WizardScaffold
import com.moo.beans.ui.wizard.components.TotalsCard
import com.moo.beans.util.formatReceiptTable
import com.moo.beans.viewmodel.WizardViewModel
import org.jetbrains.compose.resources.stringResource

@Composable
fun TotalsStep(
    viewModel: WizardViewModel,
    onClose: () -> Unit,
    onBack: () -> Unit,
    onDone: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val share = rememberLauncherShare()
    val captureController = rememberCaptureController()
    val focusManager = LocalFocusManager.current

    ScreenshotObserver {
        captureController.capture { bytes: ByteArray ->
            val text = formatReceiptTable(
                state.name,
                state.totals,
                state.grandTotal,
                state.people.find { it.id == state.payerId }
            )
            share(text, bytes)
        }
    }

    WizardScaffold(
        step = WizardStep.Totals,
        onClose = onClose,
        onBack = onBack,
        continueLabel = "Finish & Save",
        onContinue = onDone,
        secondaryAction = {
            IconButton(
                onClick = {
                    captureController.capture { bytes: ByteArray ->
                        val text = formatReceiptTable(
                            state.name,
                            state.totals,
                            state.grandTotal,
                            state.people.find { it.id == state.payerId }
                        )
                        share(text, bytes)
                    }
                },
                modifier = Modifier
                    .size(56.dp)
                    .background(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.shapes.medium)
            ) {
                Icon(
                    Icons.Default.Share,
                    contentDescription = stringResource(Res.string.totals_share_button),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                // Tapping anywhere off the title commits it and dismisses the keyboard.
                .pointerInput(Unit) { detectTapGestures { focusManager.clearFocus() } }
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            EditableReceiptName(
                name = state.name,
                onNameChange = viewModel::setName,
            )

            Capturable(controller = captureController) {
                TotalsCard(
                    totals = state.totals,
                    grandTotal = state.grandTotal,
                    unassignedItems = state.unassignedItems,
                )
            }
        }
    }
}

/**
 * The receipt's name as the screen title — an always-inline editable field (no box). Tap the text to
 * edit it in place; tap the pencil to focus with the cursor at the end. The pencil stays aligned to
 * the center of the first line even when the title wraps. (Tapping off the title commits + dismisses;
 * handled by the parent.)
 */
@Composable
private fun EditableReceiptName(
    name: String,
    onNameChange: (String) -> Unit,
) {
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val density = LocalDensity.current
    val titleStyle = MaterialTheme.typography.headlineSmall

    var value by remember { mutableStateOf(TextFieldValue(name, TextRange(name.length))) }
    // Adopt external changes to the name (e.g. a scan filled it in) without fighting local edits.
    LaunchedEffect(name) {
        if (name != value.text) value = value.copy(text = name, selection = TextRange(name.length))
    }

    // Height of a single line, so the pencil can sit at the first line's vertical center.
    val firstLineHeight = with(density) {
        val lh = titleStyle.lineHeight
        (if (lh.isSp) lh else titleStyle.fontSize * 1.3f).toDp()
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
    ) {
        BasicTextField(
            value = value,
            onValueChange = {
                value = it
                onNameChange(it.text)
            },
            modifier = Modifier
                .weight(1f)
                .focusRequester(focusRequester),
            textStyle = titleStyle.copy(color = MaterialTheme.colorScheme.onSurface),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            maxLines = 3,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Done,
            ),
            keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
            decorationBox = { inner ->
                if (value.text.isEmpty()) {
                    Text(
                        stringResource(Res.string.totals_name_placeholder),
                        style = titleStyle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                inner()
            },
        )
        Box(
            modifier = Modifier
                .padding(start = 8.dp)
                .height(firstLineHeight)
                .clickable {
                    focusRequester.requestFocus()
                    // Drop the cursor at the end of the title.
                    value = value.copy(selection = TextRange(value.text.length))
                },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Default.Edit,
                contentDescription = stringResource(Res.string.totals_name_edit),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

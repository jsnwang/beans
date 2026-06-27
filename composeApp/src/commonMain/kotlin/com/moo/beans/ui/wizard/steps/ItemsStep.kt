package com.moo.beans.ui.wizard.steps

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import beans.composeapp.generated.resources.Res
import beans.composeapp.generated.resources.items_add_button
import beans.composeapp.generated.resources.items_header_item
import beans.composeapp.generated.resources.items_header_price
import beans.composeapp.generated.resources.items_subtitle_manual
import beans.composeapp.generated.resources.items_subtitle_scan
import beans.composeapp.generated.resources.items_title
import com.moo.beans.data.LineItem
import com.moo.beans.data.ReceiptSource
import com.moo.beans.data.WizardStep
import com.moo.beans.ui.wizard.WizardScaffold
import com.moo.beans.util.toFixed2
import com.moo.beans.util.toMoney
import com.moo.beans.viewmodel.WizardViewModel
import org.jetbrains.compose.resources.stringResource

@Composable
fun ItemsStep(
    viewModel: WizardViewModel,
    onClose: () -> Unit,
    onScan: () -> Unit,
    onContinue: () -> Unit,
    onRetryImport: () -> Unit = {},
    onBack: (() -> Unit)? = null,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    var focusTargetId by remember { mutableStateOf<String?>(null) }
    var previousSize by remember { mutableStateOf(state.items.size) }

    LaunchedEffect(state.items.size) {
        if (state.items.size > previousSize) {
            focusTargetId = state.items.lastOrNull()?.id
        }
        previousSize = state.items.size
    }

    LaunchedEffect(state.items.isEmpty()) {
        if (state.items.isEmpty()) {
            viewModel.addBlankItem()
        }
    }

    val hasBlankRow = state.items.any { it.description.isBlank() && it.price == 0.0 }

    WizardScaffold(
        step = WizardStep.Items,
        onClose = onClose,
        onBack = onBack,
        continueEnabled = state.realItems.isNotEmpty(),
        onContinue = {
            viewModel.commitItems()
            onContinue()
        },
        secondaryAction = if (state.source == ReceiptSource.Scan) {
            {
                IconButton(
                    onClick = onScan,
                    modifier = Modifier
                        .size(56.dp)
                        .background(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.shapes.medium)
                ) {
                    Icon(
                        Icons.Default.CameraAlt,
                        contentDescription = "Retake picture",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else null
    ) { padding ->
      Box(modifier = Modifier.fillMaxSize().padding(padding)) {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(bottom = 32.dp),
            ) {
                item {
                    Header(source = state.source)
                }

                item {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        tonalElevation = 1.dp
                    ) {
                        Column(modifier = Modifier.padding(vertical = 16.dp)) {
                            TableHeader()
                            
                            state.items.forEachIndexed { index, item ->
                                val isLast = index == state.items.lastIndex
                                ItemRow(
                                    item = item,
                                    shouldRequestFocus = item.id == focusTargetId,
                                    onFocused = { focusTargetId = null },
                                    onDescriptionChange = { viewModel.setItemDescription(item.id, it) },
                                    onPriceChange = { viewModel.setItemPrice(item.id, it) },
                                    onRemove = { viewModel.removeItem(item.id) },
                                    onPriceNext = {
                                        if (isLast && !hasBlankRow) {
                                            viewModel.addBlankItem()
                                        }
                                    },
                                    isLast = isLast && state.itemsSubtotal == 0.0
                                )
                            }

                            val canAdd = !hasBlankRow
                            TextButton(
                                onClick = { if (canAdd) { viewModel.addBlankItem() } },
                                modifier = Modifier.padding(start = 12.dp, top = 8.dp),
                                enabled = canAdd
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(stringResource(Res.string.items_add_button))
                            }

                            if (state.realItems.isNotEmpty()) {
                                SubtotalSection(subtotal = state.itemsSubtotal)
                            }
                        }
                    }
                }
            }
        }

        // Inline loading/error for the photo-import path: the picked image is scanned by the view
        // model (no separate page), so the result surfaces right here on the Items step.
        state.scanError?.let { message ->
            ScanErrorBanner(
                message = message,
                onRetry = onRetryImport,
                onDismiss = { viewModel.clearScanError() },
                modifier = Modifier.align(Alignment.TopCenter),
            )
        }
        if (state.scanning) {
            ScanningOverlay()
        }
      }
    }
}

/** Full-bleed scrim with a spinner shown while a picked/captured image is being scanned. */
@Composable
private fun BoxScope.ScanningOverlay() {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .matchParentSize()
            .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.4f))
            // Swallow taps so nothing behind the scrim reacts mid-scan.
            .clickable(interaction, indication = null, onClick = {}),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 3.dp,
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 32.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                CircularProgressIndicator()
                Spacer(Modifier.height(16.dp))
                Text("Reading receipt…", style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}

/** Dismissible banner for a failed/empty scan, offering a re-pick or manual entry. */
@Composable
private fun ScanErrorBanner(
    message: String,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.errorContainer,
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onErrorContainer,
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                TextButton(onClick = onDismiss) { Text("Enter manually") }
                Spacer(Modifier.width(8.dp))
                TextButton(onClick = onRetry) { Text("Try another photo") }
            }
        }
    }
}

@Composable
private fun Header(source: ReceiptSource?) {
    Column(
        modifier = Modifier.padding(horizontal = 24.dp, vertical = 24.dp)
    ) {
        Text(
            stringResource(Res.string.items_title),
            style = MaterialTheme.typography.headlineLarge,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        Text(
            if (source == ReceiptSource.Scan) 
                stringResource(Res.string.items_subtitle_scan)
            else 
                stringResource(Res.string.items_subtitle_manual),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun TableHeader() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            stringResource(Res.string.items_header_item),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Text(
            stringResource(Res.string.items_header_price),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .width(110.dp)
                .padding(end = 40.dp), 
            textAlign = TextAlign.End
        )
    }
}

@Composable
private fun ItemRow(
    item: LineItem,
    shouldRequestFocus: Boolean,
    onFocused: () -> Unit,
    onDescriptionChange: (String) -> Unit,
    onPriceChange: (Double) -> Unit,
    onRemove: () -> Unit,
    onPriceNext: () -> Unit,
    isLast: Boolean
) {
    var priceText by remember(item.id) {
        mutableStateOf(if (item.price > 0.0) item.price.toFixed2() else "")
    }

    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(shouldRequestFocus) {
        if (shouldRequestFocus) {
            focusRequester.requestFocus()
            onFocused()
        }
    }

    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextField(
                value = item.description,
                onValueChange = { if (it.length <= 50) onDescriptionChange(it) },
                placeholder = { Text("Item name") },
                singleLine = true,
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(focusRequester),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent
                ),
                textStyle = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Next
                )
            )

            TextField(
                value = priceText,
                onValueChange = { input ->
                    val clean = input.replace(",", ".")
                    if (clean.isEmpty() || (clean.length <= 10 && clean.matches(Regex("""^\d*\.?\d{0,2}$""")))) {
                        priceText = clean
                        onPriceChange(clean.toDoubleOrNull() ?: 0.0)
                    }
                },
                placeholder = { 
                    Text(
                        "0.00", 
                        textAlign = TextAlign.End,
                        modifier = Modifier.fillMaxWidth()
                    ) 
                },
                prefix = { 
                    Text(
                        "$", 
                        style = MaterialTheme.typography.bodyLarge.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    ) 
                },
                singleLine = true,
                modifier = Modifier
                    .width(110.dp)
                    .onFocusChanged { focusState ->
                        if (!focusState.isFocused && priceText.isNotEmpty()) {
                            priceText = (priceText.toDoubleOrNull() ?: 0.0).toFixed2()
                        }
                    },
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent
                ),
                textStyle = MaterialTheme.typography.bodyLarge.copy(
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.End
                ),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal, 
                    imeAction = ImeAction.Next
                ),
                keyboardActions = KeyboardActions(
                    onNext = { 
                        if (priceText.isNotEmpty()) {
                            priceText = (priceText.toDoubleOrNull() ?: 0.0).toFixed2()
                        }
                        onPriceNext() 
                    }
                )
            )

            IconButton(
                onClick = onRemove,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    Icons.Default.Close,
                    contentDescription = "Delete item",
                    tint = MaterialTheme.colorScheme.error.copy(alpha = 0.6f),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        if (!isLast) {
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 24.dp),
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
            )
        }
    }
}

@Composable
private fun SubtotalSection(subtotal: Double) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 16.dp)
    ) {
        HorizontalDivider(
            thickness = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Text(
                "Subtotal",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                subtotal.toMoney(),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Black,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

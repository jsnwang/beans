package com.moo.beans.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.moo.beans.data.Receipt
import com.moo.beans.ui.components.EmptyState
import com.moo.beans.ui.components.InitialsAvatar
import com.moo.beans.ui.wizard.components.TotalsCard
import com.moo.beans.util.toMoney
import com.moo.beans.viewmodel.ReceiptsViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Fixed expand/collapse duration so we can time the "scroll into view" to land after it. */
private const val ExpandMs = 250

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ReceiptsScreen(
    viewModel: ReceiptsViewModel,
    onEdit: (String) -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val share = rememberLauncherShare()
    val listState = rememberLazyListState()

    // After an undo, scroll to the restored receipt's group header so it can't reappear off-screen.
    var pendingScrollId by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(state.groups, pendingScrollId) {
        val id = pendingScrollId ?: return@LaunchedEffect
        val headerIndex = flattenedHeaderIndexOf(state.groups, id) ?: return@LaunchedEffect
        listState.animateScrollToItem(headerIndex)
        pendingScrollId = null
    }

    if (state.isEmpty) {
        EmptyState(
            icon = Icons.AutoMirrored.Filled.ReceiptLong,
            title = "No receipts yet",
            message = "Tap the + button to scan or enter a receipt and split it.",
        )
        return
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = Color.Transparent,
    ) { padding ->
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            state.groups.forEach { group ->
                stickyHeader(key = group.dateLabel) {
                    DateHeader(group.dateLabel)
                }
                items(group.receipts, key = { it.id }) { receipt ->
                    ReceiptCard(
                        receipt = receipt,
                        modifier = Modifier.animateItem(),
                        onEdit = { onEdit(receipt.id) },
                        onShare = {
                            val text = com.moo.beans.util.formatReceiptTable(
                                receipt.name,
                                receipt.totals,
                                receipt.grandTotal,
                                receipt.people.find { it.id == receipt.payerId }
                            )
                            share(text, null)
                        },
                        onDelete = {
                            viewModel.delete(receipt.id)
                            scope.launch {
                                val result = snackbarHostState.showSnackbar(
                                    message = "Receipt deleted",
                                    actionLabel = "Undo",
                                    duration = SnackbarDuration.Short,
                                )
                                if (result == SnackbarResult.ActionPerformed) {
                                    viewModel.restore(receipt)
                                    pendingScrollId = receipt.id
                                }
                            }
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun DateHeader(label: String) {
    Text(
        text = label,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .padding(vertical = 8.dp),
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ReceiptCard(
    receipt: Receipt,
    modifier: Modifier = Modifier,
    onEdit: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit,
) {
    var expanded by rememberSaveable(receipt.id) { mutableStateOf(false) }
    var showBreakdown by rememberSaveable(receipt.id) { mutableStateOf(false) }
    val bringIntoViewRequester = remember { BringIntoViewRequester() }

    // When a card expands (or reveals its breakdown), scroll it fully into view — otherwise a card
    // near the bottom would expand half off-screen. The wait matches the fixed expand tween so we
    // bring the *final* (fully grown) bounds into view, not a mid-animation slice.
    LaunchedEffect(expanded, showBreakdown) {
        if (expanded) {
            delay(ExpandMs + 60L)
            bringIntoViewRequester.bringIntoView()
        }
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .bringIntoViewRequester(bringIntoViewRequester),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        tonalElevation = 1.dp,
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = receipt.name.ifBlank { "Receipt" },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = peopleLabel(receipt.peopleCount),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = receipt.grandTotal.toMoney(),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.primary,
                )
                Icon(
                    imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = if (expanded) "Collapse" else "Expand",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 4.dp),
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(tween(ExpandMs)) + fadeIn(tween(ExpandMs)),
                exit = shrinkVertically(tween(ExpandMs)) + fadeOut(tween(ExpandMs)),
            ) {
                Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp)) {
                    if (receipt.people.isNotEmpty()) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            receipt.people.take(10).forEach { person ->
                                InitialsAvatar(name = person.name, size = 32.dp)
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        FilledTonalButton(
                            onClick = onEdit,
                            contentPadding = PaddingValues(0.dp),
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Edit,
                                contentDescription = "Edit receipt",
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Spacer(Modifier.width(8.dp))

                        FilledTonalButton(
                            onClick = { showBreakdown = !showBreakdown },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                            modifier = Modifier.height(40.dp)
                        ) {
                            Text(
                                if (showBreakdown) "Hide breakdown" else "See breakdown",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }

                        Spacer(Modifier.weight(1f))

                        IconButton(
                            onClick = onShare,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Share,
                                contentDescription = "Share receipt",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DeleteOutline,
                                contentDescription = "Delete receipt",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = showBreakdown,
                        enter = expandVertically(tween(ExpandMs)) + fadeIn(tween(ExpandMs)),
                        exit = shrinkVertically(tween(ExpandMs)) + fadeOut(tween(ExpandMs)),
                    ) {
                        Column {
                            Spacer(Modifier.height(12.dp))
                            TotalsCard(
                                totals = receipt.totals,
                                grandTotal = receipt.grandTotal,
                                unassignedItems = receipt.unassignedItems,
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Flattened LazyColumn index of the sticky header for the group containing [receiptId], accounting
 * for one header item per group. Returns null if the receipt isn't present (e.g. not restored yet).
 */
private fun flattenedHeaderIndexOf(
    groups: List<com.moo.beans.viewmodel.ReceiptGroup>,
    receiptId: String,
): Int? {
    var index = 0
    for (group in groups) {
        val headerIndex = index
        index++ // the group's sticky header
        if (group.receipts.any { it.id == receiptId }) return headerIndex
        index += group.receipts.size
    }
    return null
}

private fun peopleLabel(count: Int): String = when (count) {
    0 -> "No people added"
    1 -> "Split between 1 person"
    else -> "Split between $count people"
}

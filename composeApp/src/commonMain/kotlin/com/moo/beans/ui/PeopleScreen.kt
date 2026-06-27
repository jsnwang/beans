package com.moo.beans.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Group
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.moo.beans.ui.components.EmptyState
import com.moo.beans.ui.components.InitialsAvatar
import com.moo.beans.util.toMoney
import com.moo.beans.viewmodel.DebtContribution
import com.moo.beans.viewmodel.PeopleViewModel
import com.moo.beans.viewmodel.PersonDebt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

/** Fixed expand/collapse duration so we can time the "scroll into view" to land after it. */
private const val ExpandMs = 250

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PeopleScreen(viewModel: PeopleViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val listState = rememberLazyListState()

    // After an undo, scroll the restored debt back into view (e.g. a top card returns to the top).
    var pendingScrollId by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(state.debts, pendingScrollId) {
        val id = pendingScrollId ?: return@LaunchedEffect
        val index = state.debts.indexOfFirst { it.id == id }
        if (index < 0) return@LaunchedEffect
        listState.animateScrollToItem(index)
        pendingScrollId = null
    }

    if (state.debts.isEmpty()) {
        EmptyState(
            icon = Icons.Default.Group,
            title = "People & balances",
            message = "Once you save receipts, this is where you'll see who owes whom.",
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
            items(state.debts, key = { it.id }) { debt ->
                DebtCard(
                    debt = debt,
                    modifier = Modifier.animateItem(),
                    onSettleUp = {
                        viewModel.settleDebt(debt)
                        scope.launch {
                            val result = snackbarHostState.showSnackbar(
                                message = "Debt settled",
                                actionLabel = "Undo",
                                duration = SnackbarDuration.Short,
                            )
                            if (result == SnackbarResult.ActionPerformed) {
                                viewModel.restoreDebt(debt)
                                pendingScrollId = debt.id
                            }
                        }
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DebtCard(
    debt: PersonDebt,
    onSettleUp: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by rememberSaveable(debt.id) { mutableStateOf(false) }
    val bringIntoViewRequester = remember { BringIntoViewRequester() }

    // Expanding a card near the bottom would otherwise grow half off-screen; scroll it fully in.
    // The wait matches the fixed expand tween so we bring the final bounds into view.
    LaunchedEffect(expanded) {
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
        tonalElevation = 1.dp
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                InitialsAvatar(name = debt.debtorName, size = 48.dp)
                Spacer(Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = debt.debtorName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "owes ${debt.creditorName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.Medium
                    )
                }
                Text(
                    text = debt.amount.toMoney(),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.error
                )
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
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
                Column(
                    modifier = Modifier
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 16.dp)
                ) {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                    
                    Text(
                        text = "Breakdown",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )

                    debt.contributions.forEach { contribution ->
                        ContributionRow(contribution, debt.creditorName)
                    }

                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = onSettleUp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Settle up")
                    }
                }
            }
        }
    }
}

@Composable
private fun ContributionRow(
    contribution: DebtContribution,
    currentCreditorName: String
) {
    // If the person who paid for THIS specific receipt IS the current creditor for the WHOLE relationship,
    // then it's a positive debt (debtor owes money).
    // If the other person paid, it's a negative debt (reduces what is owed).
    val isPositiveDebt = contribution.payerName == currentCreditorName
    val amount = if (isPositiveDebt) contribution.amount else -contribution.amount

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = contribution.receiptName,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${contribution.payerName} paid for this",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            text = amount.toMoney(),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = if (amount > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
        )
    }
}

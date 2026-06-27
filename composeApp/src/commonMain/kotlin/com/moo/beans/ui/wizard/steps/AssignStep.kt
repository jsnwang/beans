package com.moo.beans.ui.wizard.steps

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import beans.composeapp.generated.resources.Res
import beans.composeapp.generated.resources.assign_subtitle
import beans.composeapp.generated.resources.assign_title
import beans.composeapp.generated.resources.unassigned_items_warning
import com.moo.beans.data.WizardStep
import com.moo.beans.ui.wizard.WizardScaffold
import com.moo.beans.ui.wizard.components.AssignableItemRow
import com.moo.beans.viewmodel.WizardViewModel
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun AssignStep(
    viewModel: WizardViewModel,
    onClose: () -> Unit,
    onBack: () -> Unit,
    onContinue: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    WizardScaffold(
        step = WizardStep.Assign,
        onClose = onClose,
        onBack = onBack,
        continueEnabled = state.unassignedItems.isEmpty() && state.realItems.isNotEmpty(),
        onContinue = onContinue,
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 24.dp),
            contentPadding = PaddingValues(vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Text(
                    stringResource(Res.string.assign_title),
                    style = MaterialTheme.typography.headlineLarge,
                )
            }
            item {
                Text(
                    stringResource(Res.string.assign_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            items(state.realItems, key = { it.id }) { item ->
                AssignableItemRow(
                    item = item,
                    people = state.people,
                    onToggle = { personId -> viewModel.toggleAssignment(item.id, personId) },
                    onAssignAll = { viewModel.assignItemToAll(item.id) },
                    onClear = { viewModel.clearAssignments(item.id) },
                )
            }
            if (state.unassignedItems.isNotEmpty()) {
                item {
                    Text(
                        pluralStringResource(
                            Res.plurals.unassigned_items_warning,
                            state.unassignedItems.size,
                            state.unassignedItems.size
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            }
        }
    }
}

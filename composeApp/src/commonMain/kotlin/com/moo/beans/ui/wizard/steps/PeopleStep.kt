package com.moo.beans.ui.wizard.steps

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.moo.beans.data.WizardStep
import com.moo.beans.ui.wizard.WizardScaffold
import com.moo.beans.ui.wizard.components.PeoplePicker
import com.moo.beans.viewmodel.WizardViewModel

@Composable
fun PeopleStep(
    viewModel: WizardViewModel,
    onClose: () -> Unit,
    onContinue: () -> Unit,
    onBack: (() -> Unit)? = null,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    WizardScaffold(
        step = WizardStep.People,
        onClose = onClose,
        onBack = onBack,
        continueEnabled = state.people.isNotEmpty(),
        onContinue = onContinue,
    ) { padding ->
        // The PeoplePicker now contains its own LazyColumn (scrolling list).
        // To avoid the "VerticalScroll nested inside LazyColumn" crash, 
        // we remove the verticalScroll modifier from this parent Column.
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 24.dp)
            ) {
                Text(
                    "Who's splitting this?",
                    style = MaterialTheme.typography.headlineLarge,
                )
            }
            
            PeoplePicker(
                people = state.people,
                recentNames = state.recentNames,
                savedNames = state.savedNames,
                onAddPerson = viewModel::addPerson,
                onRemovePerson = viewModel::removePerson,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

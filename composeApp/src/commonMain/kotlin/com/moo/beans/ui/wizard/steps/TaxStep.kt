package com.moo.beans.ui.wizard.steps

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.moo.beans.data.WizardStep
import com.moo.beans.ui.components.BigMoneyField
import com.moo.beans.ui.components.BigQuestion
import com.moo.beans.ui.wizard.WizardScaffold
import com.moo.beans.viewmodel.WizardViewModel

@Composable
fun TaxStep(
    viewModel: WizardViewModel,
    onClose: () -> Unit,
    onBack: () -> Unit,
    onContinue: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val prefilled = state.taxFromReceipt
    WizardScaffold(
        step = WizardStep.Tax,
        onClose = onClose,
        onBack = onBack,
        onContinue = onContinue,
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 24.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.Top,
        ) {
            BigQuestion(text = "How much was the tax?")
            Spacer(Modifier.height(32.dp))
            BigMoneyField(
                value = state.tax,
                onValueChange = viewModel::setTax,
                modifier = Modifier.fillMaxWidth(),
            )
            if (prefilled) {
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "Pre-filled from your receipt — tap to edit",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

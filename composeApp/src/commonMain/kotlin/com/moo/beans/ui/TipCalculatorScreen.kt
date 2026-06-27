package com.moo.beans.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.moo.beans.ui.components.BigPillButton
import com.moo.beans.viewmodel.CalculatorViewModel

/**
 * The tip calculator opened from the wizard's Tip step. Reuses [CalculatorScreen] with the running
 * TOTAL hidden, pre-filling the bill with the receipt [subtotal] so the user can dial in a tip via
 * the slider and hand the resulting dollar amount back through [onApply].
 */
@Composable
fun TipCalculatorScreen(
    viewModel: CalculatorViewModel,
    subtotal: String,
    onApply: (String) -> Unit,
    onClose: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(subtotal) {
        if (subtotal.isNotEmpty()) viewModel.setTotal(subtotal)
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilledIconButton(
                    onClick = onClose,
                    shape = CircleShape,
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                    modifier = Modifier.size(44.dp),
                ) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = "Close")
                }
                Text(
                    text = "Tip Calculator",
                    style = MaterialTheme.typography.titleLarge,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
                Box(modifier = Modifier.size(44.dp))
            }
        },
        bottomBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 20.dp),
                contentAlignment = Alignment.Center,
            ) {
                BigPillButton(
                    label = "Apply Tip",
                    onClick = { onApply(state.tip) },
                )
            }
        },
    ) { padding ->
        CalculatorScreen(
            viewModel = viewModel,
            modifier = Modifier.padding(padding),
            showTotal = false,
        )
    }
}

package com.moo.beans.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.moo.beans.ui.components.AutoShrinkText
import com.moo.beans.ui.components.BigMoneyField
import com.moo.beans.viewmodel.CalculatorViewModel

@Composable
fun CalculatorScreen(
    viewModel: CalculatorViewModel,
    modifier: Modifier = Modifier,
    showTotal: Boolean = true,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    Surface(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            BigMoneyField(
                value = state.total,
                onValueChange = viewModel::setTotal,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = viewModel::toggleLock,
                    modifier = Modifier.size(40.dp),
                ) {
                    Icon(
                        imageVector = if (state.locked) Icons.Filled.Lock else Icons.Filled.LockOpen,
                        contentDescription = if (state.locked) "Unlock tip" else "Lock tip",
                        modifier = Modifier.size(28.dp),
                    )
                }
                Slider(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 12.dp),
                    value = state.tipPercent.toFloat(),
                    onValueChange = viewModel::setTipPercent,
                    valueRange = state.tipMin.toFloat()..state.tipMax.toFloat(),
                    enabled = !state.locked,
                )
                Box(
                    modifier = Modifier.size(40.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    AutoShrinkText(
                        text = "${state.tipPercent}%",
                        style = MaterialTheme.typography.titleLarge,
                        minFontSize = 12.sp,
                    )
                }
            }
            MoneyReadout(label = "TIP", value = state.tip)
            if (showTotal) {
                MoneyReadout(label = "TOTAL", value = state.tipPlusTotal)
            }
        }
    }
}

@Composable
private fun MoneyReadout(label: String, value: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.headlineSmall,
        )
        SelectionContainer {
            AutoShrinkText(
                text = "$$value",
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = 80.sp,
                    fontWeight = FontWeight.Black,
                ),
                minFontSize = 32.sp,
            )
        }
    }
}

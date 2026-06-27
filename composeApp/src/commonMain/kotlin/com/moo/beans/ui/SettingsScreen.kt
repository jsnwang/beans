package com.moo.beans.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.moo.beans.data.DarkModePreference
import com.moo.beans.data.SplitRule
import com.moo.beans.ui.wizard.components.RuleToggle
import com.moo.beans.viewmodel.SettingsViewModel

// ---------------------------------------------------------------------------------------------
// Settings list (top level)
// ---------------------------------------------------------------------------------------------

@Composable
fun SettingsListScreen(
    viewModel: SettingsViewModel,
    onNavigate: (String) -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    // Reflect the system setting until the user flips the switch, after which it becomes explicit.
    val systemDark = isSystemInDarkTheme()
    val darkChecked = when (state.darkMode) {
        DarkModePreference.System -> systemDark
        DarkModePreference.Light -> false
        DarkModePreference.Dark -> true
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        DarkModeToggleRow(
            checked = darkChecked,
            onCheckedChange = { on ->
                viewModel.setDarkMode(if (on) DarkModePreference.Dark else DarkModePreference.Light)
            },
        )
        SettingsNavItem("Tax/Tip Preferences") { onNavigate(Screen.SETTINGS_TAX_TIP_ROUTE) }
        SettingsNavItem("Beans Pro") { onNavigate(Screen.SETTINGS_PRO_ROUTE) }
        SettingsNavItem("Support") { onNavigate(Screen.SETTINGS_SUPPORT_ROUTE) }
    }
}

@Composable
fun TaxTipPreferencesScreen(onNavigate: (String) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        SettingsNavItem("Tip slider range") { onNavigate(Screen.SETTINGS_TIP_RANGE_ROUTE) }
        SettingsNavItem("Default split rules") { onNavigate(Screen.SETTINGS_SPLIT_RULES_ROUTE) }
    }
}

@Composable
private fun DarkModeToggleRow(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 24.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "Dark Mode",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.weight(1f),
        )
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun SettingsNavItem(
    label: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.weight(1f),
        )
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

// ---------------------------------------------------------------------------------------------
// Detail screens
// ---------------------------------------------------------------------------------------------

@Composable
fun TipRangeSettings(viewModel: SettingsViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    DetailContent {
        Text(
            text = "The tip slider on the calculator ranges between these two percentages.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        StepperRow(
            label = "Min",
            value = state.tipMin,
            canDecrement = state.tipMin > SettingsViewModel.ABSOLUTE_MIN,
            canIncrement = state.tipMin < state.tipMax - 1,
            onDecrement = viewModel::decrementMin,
            onIncrement = viewModel::incrementMin,
        )
        StepperRow(
            label = "Max",
            value = state.tipMax,
            canDecrement = state.tipMax > state.tipMin + 1,
            canIncrement = state.tipMax < SettingsViewModel.ABSOLUTE_MAX,
            onDecrement = viewModel::decrementMax,
            onIncrement = viewModel::incrementMax,
        )
    }
}

@Composable
fun SplitRulesSettings(viewModel: SettingsViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    DetailContent(spacing = 24.dp) {
        LabeledRuleToggle(
            label = "Tip split",
            rule = state.defaultTipRule,
            onRuleChange = viewModel::setDefaultTipRule,
        )
        LabeledRuleToggle(
            label = "Tax split",
            rule = state.defaultTaxRule,
            onRuleChange = viewModel::setDefaultTaxRule,
        )
        SplitRuleInfoBox()
    }
}

@Composable
fun ProScreen() {
    DetailContent {
        Text(
            text = "Beans Pro",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = "A one-time upgrade that removes ads and unlocks everything.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            ProFeature("No more banner ads")
            ProFeature("Support a small developer")
        }
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        ) {
            Text(
                text = "Coming soon — in-app purchase not available yet.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(16.dp),
            )
        }
    }
}

@Composable
fun SupportScreen() {
    val uriHandler = LocalUriHandler.current
    DetailContent(spacing = 4.dp) {
        Text(
            text = "Get help and review our policies.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 8.dp),
        )
        SupportLinkItem("Privacy Policy") { uriHandler.openUri(PRIVACY_POLICY_URL) }
        SupportLinkItem("Terms of Use") { uriHandler.openUri(TERMS_OF_USE_URL) }
        SupportLinkItem("Contact us") { uriHandler.openUri("mailto:$SUPPORT_EMAIL") }
    }
}

@Composable
private fun SupportLinkItem(label: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.weight(1f),
        )
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

// TODO: replace these placeholders with the real hosted policy URLs + support address before release.
private const val PRIVACY_POLICY_URL = "https://example.com/privacy"
private const val TERMS_OF_USE_URL = "https://example.com/terms"
private const val SUPPORT_EMAIL = "support@example.com"

/** Shared scrollable body for the settings detail screens. */
@Composable
private fun DetailContent(
    spacing: Dp = 16.dp,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(spacing),
    ) {
        content()
    }
}

// ---------------------------------------------------------------------------------------------
// Split-rule explanation (subdued, below the toggles)
// ---------------------------------------------------------------------------------------------

@Composable
private fun SplitRuleInfoBox() {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "Item costs are always billed to whoever is assigned them — this rule only " +
                    "decides how the tip and tax are shared.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            InfoLine(
                term = "Proportional",
                text = "Each person pays tip & tax in proportion to the cost of their items. " +
                    "e.g. Alice's items total $40 and Bob's $20 → a $9 tax splits to $6 / $3.",
            )
            InfoLine(
                term = "Even",
                text = "Tip & tax are divided equally between everyone. " +
                    "e.g. a $9 tax split between 3 people → $3 each.",
            )
        }
    }
}

@Composable
private fun InfoLine(term: String, text: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = term,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

// ---------------------------------------------------------------------------------------------
// Reusable controls
// ---------------------------------------------------------------------------------------------

@Composable
private fun ProFeature(text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = Icons.Filled.Check,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(12.dp))
        Text(text = text, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun LabeledRuleToggle(
    label: String,
    rule: SplitRule,
    onRuleChange: (SplitRule) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(text = label, style = MaterialTheme.typography.titleMedium)
        RuleToggle(rule = rule, onRuleChange = onRuleChange, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun StepperRow(
    label: String,
    value: Int,
    canDecrement: Boolean,
    canIncrement: Boolean,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyLarge)
        Row(verticalAlignment = Alignment.CenterVertically) {
            FilledIconButton(onClick = onDecrement, enabled = canDecrement) {
                Icon(Icons.Default.Remove, contentDescription = "Decrease $label")
            }
            Text(
                text = "$value%",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .width(56.dp),
            )
            FilledIconButton(onClick = onIncrement, enabled = canIncrement) {
                Icon(Icons.Default.Add, contentDescription = "Increase $label")
            }
        }
    }
}

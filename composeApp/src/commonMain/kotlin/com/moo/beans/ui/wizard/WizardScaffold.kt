package com.moo.beans.ui.wizard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.moo.beans.data.WizardStep
import com.moo.beans.ui.components.BigPillButton

/**
 * Shared chrome for every wizard step: top bar with optional Back + Close + progress,
 * and a bottom-centered BigPillButton that lifts above the IME when the keyboard opens.
 *
 * Steps that need different Continue placement can pass [continueLabel] = null and render their
 * own pill inside the content slot.
 */
@Composable
fun WizardScaffold(
    step: WizardStep,
    onClose: () -> Unit,
    onBack: (() -> Unit)? = null,
    continueLabel: String? = "Continue",
    continueEnabled: Boolean = true,
    onContinue: () -> Unit = {},
    secondaryAction: (@Composable RowScope.() -> Unit)? = null,
    content: @Composable (PaddingValues) -> Unit,
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { WizardTopBar(step = step, onClose = onClose, onBack = onBack) },
        bottomBar = {
            if (continueLabel != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        // Sit above whichever is taller: the keyboard or the nav bar. Using both
                        // imePadding() + navigationBarsPadding() would double-count the nav bar (the
                        // IME inset already spans it) and over-lift the button when the keyboard is up.
                        .windowInsetsPadding(WindowInsets.ime.union(WindowInsets.navigationBars))
                        .padding(horizontal = 24.dp, vertical = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (secondaryAction != null) {
                        secondaryAction()
                    }
                    BigPillButton(
                        label = continueLabel,
                        onClick = onContinue,
                        enabled = continueEnabled,
                        modifier = if (secondaryAction != null) Modifier.weight(1f) else Modifier
                    )
                }
            }
        },
        content = content,
    )
}

@Composable
private fun WizardTopBar(
    step: WizardStep,
    onClose: () -> Unit,
    onBack: (() -> Unit)?,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (onBack != null) {
                CircularBubbleIcon(
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    onClick = onBack,
                )
            } else {
                Box(modifier = Modifier.size(44.dp))
            }
            Box(modifier = Modifier.weight(1f).fillMaxWidth())
            CircularBubbleIcon(
                icon = Icons.Default.Close,
                contentDescription = "Close",
                onClick = onClose,
            )
        }
        LinearProgressIndicator(
            progress = { (step.ordinal + 1).toFloat() / WizardStep.entries.size },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .clip(MaterialTheme.shapes.small),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
            strokeCap = StrokeCap.Round,
            gapSize = 0.dp,
            drawStopIndicator = {},
        )
    }
}

@Composable
private fun CircularBubbleIcon(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
) {
    FilledIconButton(
        onClick = onClick,
        shape = CircleShape,
        colors = IconButtonDefaults.filledIconButtonColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        ),
        modifier = Modifier.size(44.dp),
    ) {
        Icon(imageVector = icon, contentDescription = contentDescription)
    }
}

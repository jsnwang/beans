package com.moo.beans.ui.wizard.components

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.moo.beans.data.Person
import com.moo.beans.ui.components.InitialsAvatar

/**
 * Redesigned PeoplePicker: list-based selection with search/add functionality.
 * Selected people are shown as chips at the top, followed by a stable list of contacts.
 */
@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun PeoplePicker(
    people: List<Person>,
    recentNames: List<String>,
    savedNames: List<String>,
    onAddPerson: (String) -> Unit,
    onRemovePerson: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var searchQuery by remember { mutableStateOf("") }

    val selectedNames = remember(people) { people.map { it.name.lowercase() }.toSet() }

    // Recent grid = the most recent receipt's people only (its own persisted list).
    val recents = remember(recentNames) { recentNames.sortedBy { it.lowercase() } }

    // People list = the full roster of everyone ever, plus anyone added this session (deduped).
    val allNames = remember(savedNames, people) {
        (savedNames + people.map { it.name })
            .distinctBy { it.lowercase() }
            .sortedBy { it.lowercase() }
    }

    val filteredNames = remember(searchQuery, allNames) {
        if (searchQuery.isBlank()) allNames
        else allNames.filter { it.contains(searchQuery, ignoreCase = true) }
    }

    val showAddAction = searchQuery.isNotBlank() &&
        allNames.none { it.equals(searchQuery.trim(), ignoreCase = true) }

    val onToggleName: (String) -> Unit = { name ->
        if (name.lowercase() in selectedNames) {
            people.find { it.name.equals(name, ignoreCase = true) }?.id?.let(onRemovePerson)
        } else {
            onAddPerson(name)
        }
    }

    Column(modifier = modifier) {
        // Search and Selection area
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .animateContentSize(animationSpec = tween(durationMillis = 200))
        ) {
            val interactionSource = remember { MutableInteractionSource() }
            BasicTextField(
                value = searchQuery,
                onValueChange = { if (it.length <= 30) searchQuery = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                interactionSource = interactionSource,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(
                    color = MaterialTheme.colorScheme.onSurface
                ),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(
                    onDone = {
                        if (showAddAction) {
                            onAddPerson(searchQuery.trim())
                            searchQuery = ""
                        }
                    },
                ),
                decorationBox = { innerTextField ->
                    TextFieldDefaults.DecorationBox(
                        value = searchQuery,
                        innerTextField = innerTextField,
                        enabled = true,
                        singleLine = true,
                        interactionSource = interactionSource,
                        visualTransformation = VisualTransformation.None,
                        placeholder = { 
                            Text(
                                "Search or add name", 
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                            ) 
                        },
                        leadingIcon = { 
                            Icon(
                                Icons.Default.Search, 
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            ) 
                        },
                        trailingIcon = if (searchQuery.isNotEmpty()) {
                            {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(
                                        Icons.Default.Close, 
                                        contentDescription = "Clear",
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        } else null,
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
                        container = {
                            OutlinedTextFieldDefaults.Container(
                                enabled = true,
                                isError = false,
                                interactionSource = interactionSource,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = Color.Transparent,
                                    unfocusedContainerColor = Color.Transparent,
                                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                                ),
                                shape = CircleShape,
                                focusedBorderThickness = 1.dp,
                                unfocusedBorderThickness = 1.dp
                            )
                        }
                    )
                }
            )

            if (people.isNotEmpty()) {
                Spacer(Modifier.height(16.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    people.forEach { person ->
                        InputChip(
                            selected = true,
                            onClick = { onRemovePerson(person.id) },
                            label = { Text(person.name) },
                            avatar = {
                                InitialsAvatar(
                                    name = person.name,
                                    size = 24.dp,
                                )
                            },
                            trailingIcon = {
                                Icon(
                                    Icons.Default.Close,
                                    contentDescription = "Remove ${person.name}",
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            colors = InputChipDefaults.inputChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            ),
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(24.dp))

        // Results list
        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(bottom = 24.dp),
        ) {
            if (searchQuery.isBlank()) {
                // Idle: Recent grid on top, full People list below.
                if (recents.isNotEmpty()) {
                    item { SectionHeader("Recent") }
                    item {
                        PeopleGrid(
                            names = recents,
                            selectedNames = selectedNames,
                            onToggle = onToggleName,
                        )
                    }
                }
                if (allNames.isNotEmpty()) {
                    item { SectionHeader("People") }
                    itemsIndexed(allNames) { index, name ->
                        PersonListItem(
                            name = name,
                            isSelected = name.lowercase() in selectedNames,
                            showDivider = index < allNames.lastIndex,
                            onClick = { onToggleName(name) },
                        )
                    }
                }
            } else {
                // Searching: add-action + flat results across everyone.
                if (showAddAction) {
                    item {
                        AddPersonItem(
                            name = searchQuery.trim(),
                            showDivider = filteredNames.isNotEmpty(),
                            onClick = {
                                onAddPerson(searchQuery.trim())
                                searchQuery = ""
                            },
                        )
                    }
                }

                if (filteredNames.isNotEmpty()) {
                    item { SectionHeader("Results") }
                    itemsIndexed(filteredNames) { index, name ->
                        PersonListItem(
                            name = name,
                            isSelected = name.lowercase() in selectedNames,
                            showDivider = index < filteredNames.lastIndex,
                            onClick = { onToggleName(name) },
                        )
                    }
                } else if (!showAddAction) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                "No results found",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
    )
}

@Composable
private fun PeopleGrid(
    names: List<String>,
    selectedNames: Set<String>,
    onToggle: (String) -> Unit,
) {
    // Side margin scales with font size so large-font users get tighter margins (more cell room),
    // and column count adapts to the available width and font scale — keeping cells edge-to-edge.
    val fontScale = LocalDensity.current.fontScale
    val horizontalMargin = (20.dp / fontScale).coerceIn(8.dp, 20.dp)
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalMargin),
    ) {
        val minCellWidth = 72.dp * fontScale
        val columns = (maxWidth.value / minCellWidth.value).toInt().coerceIn(3, 5)
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            names.chunked(columns).forEach { rowNames ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    rowNames.forEach { name ->
                        PersonGridCell(
                            name = name,
                            isSelected = name.lowercase() in selectedNames,
                            onClick = { onToggle(name) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    // Pad the final row so trailing cells keep their column width (left-aligned).
                    repeat(columns - rowNames.size) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun PersonGridCell(
    name: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box {
            InitialsAvatar(name = name, size = 56.dp)
            if (isSelected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                        .border(2.dp, MaterialTheme.colorScheme.surface, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = name,
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            color = if (isSelected) {
                MaterialTheme.colorScheme.onPrimaryContainer
            } else {
                MaterialTheme.colorScheme.onSurface
            },
        )
    }
}

@Composable
private fun AddPersonItem(
    name: String,
    showDivider: Boolean,
    onClick: () -> Unit,
) {
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = 24.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Default.Add,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
            Spacer(Modifier.width(16.dp))
            Column {
                Text(
                    text = "Add \"$name\"",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                )
                Text(
                    text = "Create a new person",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (showDivider) {
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 24.dp),
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
            )
        }
    }
}

@Composable
private fun PersonListItem(
    name: String,
    isSelected: Boolean,
    showDivider: Boolean,
    onClick: () -> Unit,
) {
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = 24.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            InitialsAvatar(name = name)
            Spacer(Modifier.width(16.dp))
            Text(
                text = name,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f),
            )
            SelectionCircle(isSelected = isSelected)
        }
        if (showDivider) {
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 24.dp),
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
            )
        }
    }
}

@Composable
private fun SelectionCircle(isSelected: Boolean) {
    val border = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
    val fill = MaterialTheme.colorScheme.primary
    Box(
        modifier = Modifier
            .size(24.dp)
            .clip(CircleShape)
            .then(
                if (isSelected) {
                    Modifier.background(fill)
                } else {
                    Modifier.border(width = 1.5.dp, color = border, shape = CircleShape)
                }
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (isSelected) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = "Selected",
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

package com.cointrend.presentation.ui.settings

import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.material3.TextButton
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.AlertDialog
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.cointrend.presentation.customcomposables.SegmentText
import com.cointrend.presentation.customcomposables.SegmentedControl
import com.cointrend.presentation.theme.CoinTrendTheme
import kotlinx.collections.immutable.ImmutableList
import kotlin.math.roundToInt

/** Thin line between the items of a settings card. */
@Composable
fun SettingsDivider() {
    HorizontalDivider(
        modifier = Modifier
            .padding(horizontal = 8.dp)
            .alpha(.2f),
        color = CoinTrendTheme.colors.secondaryText
    )
}

@Composable
private fun SettingsItemTitle(title: String, description: String?) {
    Text(
        text = title,
        fontWeight = FontWeight.SemiBold,
        color = CoinTrendTheme.colors.primaryText,
        style = MaterialTheme.typography.bodyMedium
    )
    if (description != null) {
        Text(
            text = description,
            color = CoinTrendTheme.colors.secondaryText,
            style = MaterialTheme.typography.bodySmall
        )
    }
}

/** A setting with a few short options, chosen with the app's segmented control. */
@Composable
fun <T : Any> SettingsSegmentedItem(
    title: String,
    description: String?,
    options: ImmutableList<T>,
    selected: T?,
    label: (T) -> String,
    onSelected: (T) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
    ) {
        SettingsItemTitle(title = title, description = description)

        Spacer(modifier = Modifier.size(12.dp))

        // Nothing selected until the stored setting has been read
        if (selected != null) {
            SegmentedControl(
                segments = options,
                selectedSegment = selected,
                onSegmentSelected = onSelected,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                SegmentText(label(it))
            }
        }
    }
}

/** A setting with a longer list of options, chosen from a drop-down menu. */
@Composable
fun <T : Any> SettingsDropdownItem(
    title: String,
    description: String?,
    options: List<T>,
    selected: T?,
    label: (T) -> String,
    onSelected: (T) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.DropdownList) { expanded = true }
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            SettingsItemTitle(title = title, description = description)
        }

        Spacer(modifier = Modifier.size(8.dp))

        // The menu opens next to the current value
        Box {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = selected?.let(label).orEmpty(),
                    color = CoinTrendTheme.colors.primaryText,
                    style = MaterialTheme.typography.bodyMedium
                )
                Icon(
                    imageVector = Icons.Filled.ArrowDropDown,
                    contentDescription = null,
                    tint = CoinTrendTheme.colors.secondaryText
                )
            }

            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                options.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(text = label(option)) },
                        trailingIcon = {
                            if (option == selected) {
                                Icon(imageVector = Icons.Filled.Check, contentDescription = "Selected")
                            }
                        },
                        onClick = {
                            expanded = false
                            onSelected(option)
                        }
                    )
                }
            }
        }
    }
}

/**
 * A setting whose options are steps on a scale (e.g. durations), chosen with a slider.
 * The value is saved when the slider is released.
 */
@Composable
fun <T : Any> SettingsSliderItem(
    title: String,
    options: List<T>,
    selected: T?,
    label: (T) -> String,
    onSelected: (T) -> Unit
) {
    if (selected == null || options.size < 2) return

    val selectedIndex = options.indexOf(selected).coerceAtLeast(0)
    var position by remember(selectedIndex) { mutableFloatStateOf(selectedIndex.toFloat()) }
    val shownIndex = position.roundToInt().coerceIn(0, options.lastIndex)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                SettingsItemTitle(title = title, description = null)
            }
            Text(
                text = label(options[shownIndex]),
                color = CoinTrendTheme.colors.primaryText,
                style = MaterialTheme.typography.bodyMedium
            )
        }

        Slider(
            value = position,
            onValueChange = { position = it },
            onValueChangeFinished = {
                val index = position.roundToInt().coerceIn(0, options.lastIndex)
                position = index.toFloat()
                if (index != selectedIndex) onSelected(options[index])
            },
            valueRange = 0f..options.lastIndex.toFloat(),
            // Steps between the two ends
            steps = options.size - 2,
            colors = SliderDefaults.colors(
                thumbColor = CoinTrendTheme.colors.primaryText,
                activeTrackColor = CoinTrendTheme.colors.primaryText,
                inactiveTrackColor = CoinTrendTheme.colors.selectedCard,
                activeTickColor = CoinTrendTheme.colors.background,
                inactiveTickColor = CoinTrendTheme.colors.secondaryText
            )
        )
    }
}

/** A setting with a value that opens a dialog when tapped, e.g. the API key. */
@Composable
fun SettingsValueItem(
    title: String,
    description: String?,
    value: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            SettingsItemTitle(title = title, description = description)
        }

        Spacer(modifier = Modifier.size(8.dp))

        Text(
            text = value,
            color = CoinTrendTheme.colors.primaryText,
            style = MaterialTheme.typography.bodyMedium
        )
    }
}

/** Shows only the end of an API key, e.g. "•••• 9f2c". */
fun maskApiKey(apiKey: String): String {
    return if (apiKey.isEmpty()) "Not set" else "•••• " + apiKey.takeLast(4)
}

/** Asks the personal CoinGecko API key; an empty key removes it. */
@Composable
fun ApiKeyDialog(
    currentKey: String,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var apiKey by remember { mutableStateOf(currentKey) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = "CoinGecko API key") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Optional. With a free Demo key the app gets its own rate limit instead of " +
                            "sharing one with everyone on the same network, so there are fewer " +
                            "\"service at capacity\" errors. Create one in the Developer Dashboard " +
                            "on coingecko.com (free Demo plan). Pro keys are not supported.",
                    style = MaterialTheme.typography.bodyMedium
                )

                OutlinedTextField(
                    value = apiKey,
                    onValueChange = { apiKey = it.trim() },
                    label = { Text("Demo API key") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CoinTrendTheme.colors.primaryText,
                        focusedLabelColor = CoinTrendTheme.colors.primaryText,
                        cursorColor = CoinTrendTheme.colors.primaryText
                    ),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Ascii,
                        autoCorrectEnabled = false
                    )
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(apiKey) }) {
                Text(text = "Save", color = CoinTrendTheme.colors.primaryText)
            }
        },
        dismissButton = {
            Row {
                if (currentKey.isNotEmpty()) {
                    TextButton(onClick = { onSave("") }) {
                        Text(text = "Remove", color = CoinTrendTheme.colors.secondaryText)
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text(text = "Cancel", color = CoinTrendTheme.colors.secondaryText)
                }
            }
        }
    )
}

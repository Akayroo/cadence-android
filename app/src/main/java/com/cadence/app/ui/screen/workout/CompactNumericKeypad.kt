package com.cadence.app.ui.screen.workout

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.cadence.app.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CompactNumericKeypadSheet(
    target: KeypadTarget,
    onDismiss: () -> Unit,
    onCommit: (String) -> Unit,
) {
    var input by remember(target) { mutableStateOf(target.initialText) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = target.title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
            )

            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = MaterialTheme.shapes.medium,
            ) {
                Text(
                    text = if (input.isEmpty()) "0" else input,
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                )
            }

            val rows = listOf(
                listOf("7", "8", "9"),
                listOf("4", "5", "6"),
                listOf("1", "2", "3"),
            )
            rows.forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    row.forEach { digit ->
                        FilledTonalButton(
                            onClick = { input = appendChar(input, digit, target.allowDecimal) },
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp),
                        ) {
                            Text(text = digit, style = MaterialTheme.typography.titleLarge)
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (target.allowDecimal) {
                    FilledTonalButton(
                        onClick = { input = appendChar(input, ".", allowDecimal = true) },
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp),
                    ) {
                        Text(text = ",", style = MaterialTheme.typography.titleLarge)
                    }
                } else {
                    OutlinedButton(
                        onClick = { input = "" },
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp),
                    ) {
                        Text(text = "C", style = MaterialTheme.typography.titleMedium)
                    }
                }

                FilledTonalButton(
                    onClick = { input = appendChar(input, "0", target.allowDecimal) },
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp),
                ) {
                    Text(text = "0", style = MaterialTheme.typography.titleLarge)
                }

                FilledTonalButton(
                    onClick = {
                        if (input.isNotEmpty()) {
                            input = input.dropLast(1)
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Backspace,
                        contentDescription = null,
                    )
                }
            }

            Button(
                onClick = { onCommit(input) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
            ) {
                Text(
                    text = stringResource(id = R.string.keypad_done),
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        }
    }
}

private fun appendChar(current: String, char: String, allowDecimal: Boolean): String {
    if (char == ".") {
        if (!allowDecimal || current.contains('.')) return current
        return if (current.isEmpty()) "0." else "$current."
    }
    if (current == "0") return char
    return if (current.length < 7) "$current$char" else current
}

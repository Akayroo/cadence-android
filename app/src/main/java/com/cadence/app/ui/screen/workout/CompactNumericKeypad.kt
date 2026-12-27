package com.cadence.app.ui.screen.workout

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.material3.rememberModalBottomSheetState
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
import com.cadence.app.core.format.UnitFormatter
import com.cadence.app.ui.theme.CadenceMonoFont
import com.cadence.app.ui.theme.cadenceSpecularBorder

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CompactNumericKeypadSheet(
    target: KeypadTarget,
    onDismiss: () -> Unit,
    onCommit: (String) -> Unit,
) {
    var input by remember(target) { mutableStateOf(target.initialText) }
    var isPreselected by remember(target) { mutableStateOf(target.initialText.isNotEmpty()) }

    val handleDigit: (String) -> Unit = { digit ->
        if (isPreselected) {
            input = digit
            isPreselected = false
        } else {
            input = appendChar(input, digit, target.allowDecimal)
        }
    }

    val handleDecimalSuffix: (String) -> Unit = { suffix ->
        if (isPreselected) {
            input = if (suffix == ".") "0." else "0$suffix"
            isPreselected = false
        } else if (suffix == ".") {
            input = appendChar(input, ".", allowDecimal = true)
        } else {
            val base = input.substringBefore('.').ifEmpty { "0" }
            input = "$base$suffix"
        }
    }

    val handleHalfIncrement: () -> Unit = {
        val current = input.replace(',', '.').toDoubleOrNull() ?: 0.0
        val next = (current + 0.5).coerceAtLeast(0.0)
        input = UnitFormatter.formatDecimal(next, maxDecimals = 1).replace(',', '.')
        isPreselected = false
    }

    val handleClear: () -> Unit = {
        input = ""
        isPreselected = false
    }

    val handleBackspace: () -> Unit = {
        if (isPreselected) {
            input = ""
            isPreselected = false
        } else if (input.isNotEmpty()) {
            input = input.dropLast(1)
        }
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
    ) {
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
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                ) {
                    val displayed = if (input.isEmpty()) "0" else input.replace('.', ',')
                    Surface(
                        color = if (isPreselected && input.isNotEmpty()) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Text(
                            text = displayed,
                            style = MaterialTheme.typography.displaySmall.copy(
                                fontFamily = CadenceMonoFont,
                            ),
                            color = if (isPreselected && input.isNotEmpty()) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
            }

            if (target.allowDecimal) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val isRepsField = target.field == KeypadField.REPS || target.field == KeypadField.REPS_RIGHT
                    if (isRepsField) {
                        OutlinedButton(
                            onClick = handleHalfIncrement,
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp),
                        ) {
                            Text(text = "+0,5", maxLines = 1, softWrap = false)
                        }
                        OutlinedButton(
                            onClick = { handleDecimalSuffix(".") },
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp),
                        ) {
                            Text(
                                text = ",",
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    } else if (target.field == KeypadField.WEIGHT) {
                        OutlinedButton(
                            onClick = { handleDecimalSuffix(".") },
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp),
                        ) {
                            Text(
                                text = ",",
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                        OutlinedButton(
                            onClick = { handleDecimalSuffix(".5") },
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp),
                        ) {
                            Text(text = ",5", maxLines = 1, softWrap = false)
                        }
                        OutlinedButton(
                            onClick = { handleDecimalSuffix(".25") },
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp),
                        ) {
                            Text(text = ",25", maxLines = 1, softWrap = false)
                        }
                    } else {
                        OutlinedButton(
                            onClick = { handleDecimalSuffix(".") },
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp),
                        ) {
                            Text(
                                text = ",",
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }
            }

            val rows = listOf(
                listOf("1", "2", "3"),
                listOf("4", "5", "6"),
                listOf("7", "8", "9"),
            )
            rows.forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    row.forEach { digit ->
                        FilledTonalButton(
                            onClick = { handleDigit(digit) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp),
                        ) {
                            Text(
                                text = digit,
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontFamily = CadenceMonoFont,
                                ),
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedButton(
                    onClick = handleClear,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp),
                ) {
                    Text(
                        text = "C",
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = CadenceMonoFont),
                    )
                }

                FilledTonalButton(
                    onClick = { handleDigit("0") },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp),
                ) {
                    Text(
                        text = "0",
                        style = MaterialTheme.typography.titleLarge.copy(fontFamily = CadenceMonoFont),
                    )
                }

                FilledTonalButton(
                    onClick = handleBackspace,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Backspace,
                        contentDescription = null,
                    )
                }
            }

            Button(
                onClick = { onCommit(input) },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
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

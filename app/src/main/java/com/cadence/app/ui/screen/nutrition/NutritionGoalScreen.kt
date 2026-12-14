package com.cadence.app.ui.screen.nutrition

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cadence.app.R
import com.cadence.app.core.model.NutritionGoalType

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NutritionGoalScreen(
    onSaved: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: NutritionViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val existing = uiState.summary.activeGoal

    var goalType by remember { mutableStateOf(NutritionGoalType.MAINTENANCE) }
    var kcal by remember { mutableStateOf("2400") }
    var protein by remember { mutableStateOf("160") }
    var carbs by remember { mutableStateOf("260") }
    var fat by remember { mutableStateOf("75") }
    var fiber by remember { mutableStateOf("30") }
    var water by remember { mutableStateOf("2500") }

    LaunchedEffect(existing?.id) {
        if (existing != null) {
            goalType = existing.goalType
            kcal = existing.targetKcal.toString()
            protein = existing.targetProteinG.toString()
            carbs = existing.targetCarbsG.toString()
            fat = existing.targetFatG.toString()
            fiber = existing.targetFiberG.toString()
            water = existing.targetWaterMl.toString()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = stringResource(id = R.string.nutrition_goal_type_label),
            style = MaterialTheme.typography.labelLarge,
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NutritionGoalType.entries.forEach { type ->
                FilterChip(
                    selected = goalType == type,
                    onClick = { goalType = type },
                    label = { Text(text = goalTypeLabel(type)) },
                )
            }
        }

        OutlinedTextField(
            value = kcal,
            onValueChange = { kcal = it },
            label = { Text(text = "Calories cibles (kcal)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = protein,
                onValueChange = { protein = it },
                label = { Text(text = "${stringResource(id = R.string.nutrition_protein_label)} (g)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
                value = carbs,
                onValueChange = { carbs = it },
                label = { Text(text = "${stringResource(id = R.string.nutrition_carbs_label)} (g)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = fat,
                onValueChange = { fat = it },
                label = { Text(text = "${stringResource(id = R.string.nutrition_fat_label)} (g)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
                value = fiber,
                onValueChange = { fiber = it },
                label = { Text(text = "${stringResource(id = R.string.nutrition_fiber_label)} (g)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
        }
        OutlinedTextField(
            value = water,
            onValueChange = { water = it },
            label = { Text(text = "${stringResource(id = R.string.nutrition_water_label)} (ml)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

        Button(
            onClick = {
                viewModel.saveGoal(
                    goalType = goalType,
                    targetKcal = kcal.toIntOrNull() ?: 2400,
                    targetProteinG = protein.toIntOrNull() ?: 160,
                    targetCarbsG = carbs.toIntOrNull() ?: 260,
                    targetFatG = fat.toIntOrNull() ?: 75,
                    targetFiberG = fiber.toIntOrNull() ?: 30,
                    targetWaterMl = water.toIntOrNull() ?: 2500,
                )
                onSaved()
            },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(text = stringResource(id = R.string.nutrition_goal_save_button))
        }
    }
}

@Composable
private fun goalTypeLabel(type: NutritionGoalType): String = when (type) {
    NutritionGoalType.BULK -> stringResource(id = R.string.nutrition_goal_bulk)
    NutritionGoalType.MAINTENANCE -> stringResource(id = R.string.nutrition_goal_maintenance)
    NutritionGoalType.CUT -> stringResource(id = R.string.nutrition_goal_cut)
    NutritionGoalType.PERFORMANCE -> stringResource(id = R.string.nutrition_goal_performance)
    NutritionGoalType.RECOMPOSITION -> stringResource(id = R.string.nutrition_goal_recomp)
}

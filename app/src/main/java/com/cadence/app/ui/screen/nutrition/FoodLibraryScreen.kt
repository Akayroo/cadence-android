package com.cadence.app.ui.screen.nutrition

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cadence.app.R
import com.cadence.app.core.model.NutritionReferenceUnit
import com.cadence.app.domain.model.Food
import kotlin.math.roundToInt

@Composable
fun FoodLibraryScreen(
    modifier: Modifier = Modifier,
    viewModel: NutritionViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var query by remember { mutableStateOf("") }
    var favoritesOnly by remember { mutableStateOf(false) }
    var editingFood by remember { mutableStateOf<Food?>(null) }
    var isCreating by remember { mutableStateOf(false) }

    val importCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        if (uri != null) viewModel.importFoodsCsv(uri)
    }

    val filtered = remember(uiState.foods, query, favoritesOnly) {
        val q = query.trim().lowercase()
        uiState.foods.filter { food ->
            (!favoritesOnly || food.isFavorite) &&
                (q.isEmpty() || food.name.lowercase().contains(q))
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        floatingActionButton = {
            FloatingActionButton(onClick = { isCreating = true }) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = stringResource(id = R.string.nutrition_new_food_button),
                )
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text(text = stringResource(id = R.string.nutrition_search_food_hint)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilterChip(
                    selected = favoritesOnly,
                    onClick = { favoritesOnly = !favoritesOnly },
                    label = { Text(text = stringResource(id = R.string.nutrition_favorites_only)) },
                )
                OutlinedButton(
                    onClick = { importCsvLauncher.launch(arrayOf("text/csv", "text/plain", "*/*")) },
                ) {
                    Text(text = stringResource(id = R.string.food_import_csv_button))
                }
            }
            uiState.csvImportStatus?.let { msg ->
                Text(
                    text = msg,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(filtered, key = { it.id }) { food ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { editingFood = food },
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer,
                        ),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = food.name + if (food.isVerifiedByUser) " ✓" else "",
                                    style = MaterialTheme.typography.titleSmall,
                                )
                                Text(
                                    text = "${food.kcalPer100.roundToInt()} kcal · P ${food.proteinPer100.roundToInt()}g · G ${food.carbsPer100.roundToInt()}g · L ${food.fatPer100.roundToInt()}g",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            IconButton(onClick = { viewModel.toggleFoodFavorite(food) }) {
                                Icon(
                                    imageVector = if (food.isFavorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                                    contentDescription = null,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (isCreating || editingFood != null) {
        FoodEditDialog(
            food = editingFood,
            onDismiss = {
                isCreating = false
                editingFood = null
            },
            onSave = { name, brand, kcal, protein, carbs, fat, fiber, verified ->
                viewModel.saveFood(
                    existingId = editingFood?.id,
                    name = name,
                    brand = brand,
                    referenceUnit = editingFood?.referenceUnit ?: NutritionReferenceUnit.GRAM,
                    kcalPer100 = kcal,
                    proteinPer100 = protein,
                    carbsPer100 = carbs,
                    fatPer100 = fat,
                    fiberPer100 = fiber,
                    isVerifiedByUser = verified,
                )
                isCreating = false
                editingFood = null
            },
        )
    }
}

@Composable
private fun FoodEditDialog(
    food: Food?,
    onDismiss: () -> Unit,
    onSave: (String, String?, Double, Double, Double, Double, Double?, Boolean) -> Unit,
) {
    var name by remember { mutableStateOf(food?.name.orEmpty()) }
    var brand by remember { mutableStateOf(food?.brand.orEmpty()) }
    var kcal by remember { mutableStateOf(food?.kcalPer100?.toString() ?: "0") }
    var protein by remember { mutableStateOf(food?.proteinPer100?.toString() ?: "0") }
    var carbs by remember { mutableStateOf(food?.carbsPer100?.toString() ?: "0") }
    var fat by remember { mutableStateOf(food?.fatPer100?.toString() ?: "0") }
    var fiber by remember { mutableStateOf(food?.fiberPer100?.toString() ?: "0") }
    var verified by remember { mutableStateOf(food?.isVerifiedByUser ?: true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = food?.name ?: stringResource(id = R.string.nutrition_new_food_button),
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(text = stringResource(id = R.string.nutrition_food_name_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = brand,
                    onValueChange = { brand = it },
                    label = { Text(text = stringResource(id = R.string.nutrition_food_brand_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = kcal,
                        onValueChange = { kcal = it },
                        label = { Text(text = "Kcal", maxLines = 1) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = protein,
                        onValueChange = { protein = it },
                        label = { Text(text = "Prot. (g)", maxLines = 1) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = carbs,
                        onValueChange = { carbs = it },
                        label = { Text(text = "Gluc. (g)", maxLines = 1) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = fat,
                        onValueChange = { fat = it },
                        label = { Text(text = "Lip. (g)", maxLines = 1) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                OutlinedTextField(
                    value = fiber,
                    onValueChange = { fiber = it },
                    label = { Text(text = stringResource(id = R.string.nutrition_food_fiber_label)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = verified, onCheckedChange = { verified = it })
                    Text(text = stringResource(id = R.string.nutrition_food_verified_label))
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        name,
                        brand,
                        kcal.replace(',', '.').toDoubleOrNull() ?: 0.0,
                        protein.replace(',', '.').toDoubleOrNull() ?: 0.0,
                        carbs.replace(',', '.').toDoubleOrNull() ?: 0.0,
                        fat.replace(',', '.').toDoubleOrNull() ?: 0.0,
                        fiber.replace(',', '.').toDoubleOrNull(),
                        verified,
                    )
                },
                enabled = name.isNotBlank(),
            ) {
                Text(text = stringResource(id = R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(id = R.string.action_cancel))
            }
        },
    )
}

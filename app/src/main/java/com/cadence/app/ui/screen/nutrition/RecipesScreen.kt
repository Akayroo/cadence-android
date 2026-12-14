package com.cadence.app.ui.screen.nutrition

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.runtime.mutableStateListOf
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
import com.cadence.app.domain.model.RecipeIngredient
import java.util.UUID
import kotlin.math.roundToInt

@Composable
fun RecipesScreen(
    onRecipeAddedToMeal: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: NutritionViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showCreateDialog by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        floatingActionButton = {
            FloatingActionButton(onClick = { showCreateDialog = true }) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = stringResource(id = R.string.recipe_new_button),
                )
            }
        },
    ) { innerPadding ->
        if (uiState.recipes.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(16.dp),
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = stringResource(id = R.string.recipe_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(uiState.recipes, key = { it.id }) { recipe ->
                    val summary = viewModel.calculateRecipeNutrition(recipe)
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer,
                        ),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(text = recipe.name, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = "${recipe.ingredients.size} ingrédient(s) · ${recipe.servingsCount.roundToInt()} portion(s)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                IconButton(onClick = { viewModel.archiveRecipe(recipe.id) }) {
                                    Icon(imageVector = Icons.Filled.Delete, contentDescription = null)
                                }
                            }
                            Text(
                                text = "Par portion : ${summary.perServing.kcal.roundToInt()} kcal · P ${summary.perServing.proteinG.roundToInt()}g · G ${summary.perServing.carbsG.roundToInt()}g · L ${summary.perServing.fatG.roundToInt()}g",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Button(
                                onClick = {
                                    viewModel.addRecipeToToday(recipe)
                                    onRecipeAddedToMeal()
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(text = stringResource(id = R.string.recipe_add_to_today_button))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        CreateRecipeDialog(
            foods = uiState.foods,
            onDismiss = { showCreateDialog = false },
            onSave = { name, servings, ingredients ->
                viewModel.saveRecipe(name, servings, ingredients)
                showCreateDialog = false
            },
        )
    }
}

@Composable
private fun CreateRecipeDialog(
    foods: List<Food>,
    onDismiss: () -> Unit,
    onSave: (String, Double, List<RecipeIngredient>) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var servingsText by remember { mutableStateOf("2") }
    var gramsText by remember { mutableStateOf("100") }
    val selectedIngredients = remember { mutableStateListOf<Pair<Food, Double>>() }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(id = R.string.recipe_new_button)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(text = stringResource(id = R.string.recipe_name_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = servingsText,
                        onValueChange = { servingsText = it },
                        label = { Text(text = stringResource(id = R.string.recipe_servings_label)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = gramsText,
                        onValueChange = { gramsText = it },
                        label = { Text(text = "g / ml à ajouter") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                if (selectedIngredients.isNotEmpty()) {
                    Text(
                        text = selectedIngredients.joinToString(", ") { (f, qty) ->
                            "${f.name} (${qty.roundToInt()})"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    items(foods.take(8), key = { it.id }) { food ->
                        OutlinedButton(
                            onClick = {
                                val qty = gramsText.replace(',', '.').toDoubleOrNull() ?: 100.0
                                selectedIngredients += food to qty.coerceAtLeast(1.0)
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(text = "+ ${food.name}")
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val servings = servingsText.replace(',', '.').toDoubleOrNull() ?: 1.0
                    val ingredients = selectedIngredients.map { (food, qty) ->
                        val unit = if (food.referenceUnit == NutritionReferenceUnit.MILLILITER) "ml" else "g"
                        RecipeIngredient(
                            id = UUID.randomUUID().toString(),
                            recipeId = "",
                            foodId = food.id,
                            quantity = qty,
                            unit = unit,
                            baseAmountGramsOrMl = qty,
                        )
                    }
                    onSave(name, servings, ingredients)
                },
                enabled = name.isNotBlank() && selectedIngredients.isNotEmpty(),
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

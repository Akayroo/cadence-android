package com.cadence.app.ui.screen.nutrition

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cadence.app.R
import com.cadence.app.core.format.UnitFormatter
import com.cadence.app.core.model.MealType
import com.cadence.app.core.model.NutritionReferenceUnit
import com.cadence.app.domain.model.Food
import com.cadence.app.domain.model.FoodServing
import com.cadence.app.domain.model.Meal
import com.cadence.app.ui.components.CadenceIconBadge
import com.cadence.app.ui.components.CadenceProgressBar
import com.cadence.app.ui.components.CadenceStatTile
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

private val DISPLAY_DATE_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NutritionScreen(
    onOpenFoods: () -> Unit,
    onOpenTemplates: () -> Unit,
    onOpenGoals: () -> Unit,
    onOpenRecipes: () -> Unit = {},
    onOpenScanner: () -> Unit = {},
    onOpenInsights: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: NutritionViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    var addingForMealType by remember { mutableStateOf<MealType?>(null) }
    var duplicatingForMealType by remember { mutableStateOf<MealType?>(null) }
    var savingTemplateMeal by remember { mutableStateOf<Meal?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            text = stringResource(id = R.string.nutrition_estimation_notice),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            IconButton(onClick = { viewModel.selectDate(uiState.selectedDate.minusDays(1)) }) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = null,
                )
            }
            Text(
                text = DISPLAY_DATE_FORMAT.format(uiState.selectedDate),
                style = MaterialTheme.typography.titleMedium,
            )
            IconButton(onClick = { viewModel.selectDate(uiState.selectedDate.plusDays(1)) }) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                )
            }
        }

        // Daily summary card: kcal, protein, carbs, fat, fiber, water
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
            ),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                val summary = uiState.summary
                val goal = summary.activeGoal
                val ctx = uiState.trainingContext
                val effectiveKcalTarget = ctx?.adjustedTargetKcal ?: goal?.targetKcal
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(id = R.string.nutrition_summary_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = if (effectiveKcalTarget != null) {
                            stringResource(
                                id = R.string.nutrition_kcal_target,
                                summary.consumed.kcal.roundToInt(),
                                effectiveKcalTarget,
                            )
                        } else {
                            stringResource(
                                id = R.string.nutrition_kcal_value,
                                summary.consumed.kcal.roundToInt(),
                            )
                        },
                        style = MaterialTheme.typography.titleMedium,
                    )
                }

                if (goal != null && goal.useTrainingDaySplit && ctx != null &&
                    ctx.classification != com.cadence.app.domain.usecase.TrainingDayClassification.REST &&
                    ctx.adjustedTargetKcal != null && ctx.adjustedTargetCarbsG != null
                ) {
                    Text(
                        text = stringResource(
                            id = R.string.nutrition_training_day_adjusted,
                            ctx.adjustedTargetKcal,
                            ctx.adjustedTargetCarbsG,
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }

                if (effectiveKcalTarget != null) {
                    CadenceProgressBar(
                        progress = (summary.consumed.kcal / effectiveKcalTarget.coerceAtLeast(1))
                            .toFloat()
                            .coerceIn(0f, 1f),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CadenceStatTile(
                        label = stringResource(id = R.string.nutrition_protein_label),
                        value = "${summary.consumed.proteinG.roundToInt()} g",
                        subtitle = goal?.let { "/ ${it.targetProteinG} g" },
                        modifier = Modifier.weight(1f),
                    )
                    CadenceStatTile(
                        label = stringResource(id = R.string.nutrition_carbs_label),
                        value = "${summary.consumed.carbsG.roundToInt()} g",
                        subtitle = goal?.let { "/ ${it.targetCarbsG} g" },
                        modifier = Modifier.weight(1f),
                    )
                    CadenceStatTile(
                        label = stringResource(id = R.string.nutrition_fat_label),
                        value = "${summary.consumed.fatG.roundToInt()} g",
                        subtitle = goal?.let { "/ ${it.targetFatG} g" },
                        modifier = Modifier.weight(1f),
                    )
                }

                MacroProgressRow(
                    label = stringResource(id = R.string.nutrition_fiber_label),
                    consumed = summary.consumed.fiberG,
                    target = goal?.targetFiberG,
                    unit = "g",
                )
                if (uiState.estimatedWorkoutKcal > 0) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "Dépense séance est.",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Text(
                            text = "~${uiState.estimatedWorkoutKcal} kcal",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(id = R.string.nutrition_water_label),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Text(
                            text = "${summary.waterMl} ml" + (goal?.let { " / ${it.targetWaterMl} ml" } ?: ""),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.secondary,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                    if (goal != null && goal.targetWaterMl > 0) {
                        CadenceProgressBar(
                            progress = summary.waterMl.toFloat() / goal.targetWaterMl.toFloat(),
                            color = MaterialTheme.colorScheme.secondary,
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilledTonalButton(
                            onClick = { viewModel.addWater(250) },
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        ) {
                            Text(
                                text = stringResource(id = R.string.nutrition_add_water_250),
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                        FilledTonalButton(
                            onClick = { viewModel.addWater(500) },
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        ) {
                            Text(
                                text = stringResource(id = R.string.nutrition_add_water_500),
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }
            }
        }

        // Quick navigation grid (3x2 tiles, icon + single-line label)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            NutritionQuickTile(
                icon = Icons.Filled.RestaurantMenu,
                label = stringResource(id = R.string.nutrition_action_foods),
                onClick = onOpenFoods,
                modifier = Modifier.weight(1f),
            )
            NutritionQuickTile(
                icon = Icons.Filled.Bookmark,
                label = stringResource(id = R.string.nutrition_action_templates),
                onClick = onOpenTemplates,
                modifier = Modifier.weight(1f),
            )
            NutritionQuickTile(
                icon = Icons.Filled.Flag,
                label = stringResource(id = R.string.nutrition_action_goals),
                onClick = onOpenGoals,
                modifier = Modifier.weight(1f),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            NutritionQuickTile(
                icon = Icons.AutoMirrored.Filled.MenuBook,
                label = stringResource(id = R.string.nutrition_action_recipes),
                onClick = onOpenRecipes,
                modifier = Modifier.weight(1f),
            )
            NutritionQuickTile(
                icon = Icons.Filled.QrCodeScanner,
                label = stringResource(id = R.string.nutrition_action_scanner),
                onClick = onOpenScanner,
                modifier = Modifier.weight(1f),
            )
            NutritionQuickTile(
                icon = Icons.Filled.Analytics,
                label = stringResource(id = R.string.nutrition_action_insights),
                onClick = onOpenInsights,
                modifier = Modifier.weight(1f),
            )
        }

        // Meals by MealType
        MealType.entries.forEach { mealType ->
            val meal = uiState.meals.firstOrNull { it.mealType == mealType }
            val mealKcal = meal?.items?.sumOf { it.kcalSnapshot }?.roundToInt() ?: 0
            val mealProtein = meal?.items?.sumOf { it.proteinSnapshot }?.roundToInt() ?: 0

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
                        Text(
                            text = mealTypeLabel(mealType),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = "$mealKcal kcal · ${mealProtein} g P",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }

                    if (meal == null || meal.items.isEmpty()) {
                        Text(
                            text = stringResource(id = R.string.nutrition_empty_meal),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        meal.items.forEach { item ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${item.displayNameSnapshot} (${UnitFormatter.formatDecimal(item.quantity, 1)} ${item.unit})",
                                        style = MaterialTheme.typography.bodyMedium,
                                    )
                                    Text(
                                        text = "${item.kcalSnapshot.roundToInt()} kcal · P ${item.proteinSnapshot.roundToInt()}g · G ${item.carbsSnapshot.roundToInt()}g · L ${item.fatSnapshot.roundToInt()}g",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                IconButton(onClick = { viewModel.deleteMealItem(item.id) }) {
                                    Icon(
                                        imageVector = Icons.Filled.Delete,
                                        contentDescription = null,
                                    )
                                }
                            }
                        }
                    }

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        FilledTonalButton(
                            onClick = { addingForMealType = mealType },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        ) {
                            Icon(imageVector = Icons.Filled.Add, contentDescription = null)
                            Text(
                                text = stringResource(id = R.string.nutrition_add_food_button),
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(start = 4.dp),
                            )
                        }
                        val yesterdaySameMeal = uiState.recentMeals.firstOrNull {
                            it.date == uiState.selectedDate.minusDays(1) &&
                                it.mealType == mealType &&
                                it.items.isNotEmpty()
                        }
                        if (yesterdaySameMeal != null) {
                            OutlinedButton(
                                onClick = { viewModel.duplicateMealToToday(yesterdaySameMeal.id, mealType) },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            ) {
                                Text(
                                    text = "Copier hier",
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                        if (uiState.recentMeals.isNotEmpty()) {
                            OutlinedButton(
                                onClick = { duplicatingForMealType = mealType },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            ) {
                                Text(
                                    text = stringResource(id = R.string.nutrition_duplicate_prev_button),
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                        if (meal != null && meal.items.isNotEmpty()) {
                            TextButton(onClick = { savingTemplateMeal = meal }) {
                                Text(
                                    text = stringResource(id = R.string.nutrition_save_as_template_button),
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    addingForMealType?.let { targetType ->
        AddFoodToMealDialog(
            mealType = targetType,
            foods = uiState.foods,
            onDismiss = { addingForMealType = null },
            onConfirm = { food, qty, unit, serving ->
                viewModel.addFoodToMeal(targetType, food, qty, unit, serving)
                addingForMealType = null
            },
        )
    }

    duplicatingForMealType?.let { targetType ->
        DuplicateMealDialog(
            recentMeals = uiState.recentMeals,
            onDismiss = { duplicatingForMealType = null },
            onSelectMeal = { sourceMeal ->
                viewModel.duplicateMealToToday(sourceMeal.id, targetType)
                duplicatingForMealType = null
            },
        )
    }

    savingTemplateMeal?.let { sourceMeal ->
        SaveTemplateDialog(
            onDismiss = { savingTemplateMeal = null },
            onConfirm = { name ->
                viewModel.saveMealAsTemplate(sourceMeal.id, name)
                savingTemplateMeal = null
            },
        )
    }
}

@Composable
private fun NutritionQuickTile(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            CadenceIconBadge(icon = icon)
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun MacroProgressRow(
    label: String,
    consumed: Double,
    target: Int?,
    unit: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium)
        val valueText = if (target != null) {
            "${consumed.roundToInt()} / $target $unit"
        } else {
            "${consumed.roundToInt()} $unit"
        }
        Text(
            text = valueText,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddFoodToMealDialog(
    mealType: MealType,
    foods: List<Food>,
    onDismiss: () -> Unit,
    onConfirm: (Food, Double, String, FoodServing?) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var selectedFood by remember { mutableStateOf<Food?>(null) }
    var selectedServing by remember { mutableStateOf<FoodServing?>(null) }
    var quantityText by remember { mutableStateOf("100") }

    val filteredFoods = remember(query, foods) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) foods else foods.filter { it.name.lowercase().contains(q) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(
                    id = R.string.nutrition_pick_food_title,
                    mealTypeLabel(mealType),
                ),
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (selectedFood == null) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        label = { Text(text = stringResource(id = R.string.nutrition_search_food_hint)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 300.dp)
                            .padding(top = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        items(filteredFoods.take(12), key = { it.id }) { food ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selectedFood = food
                                        selectedServing = food.servings.firstOrNull()
                                        quantityText = if (selectedServing != null) "1" else "100"
                                    },
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                ),
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(
                                        text = if (food.isFavorite) "★ ${food.name}" else food.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                    )
                                    Text(
                                        text = "${food.kcalPer100.roundToInt()} kcal · P ${food.proteinPer100.roundToInt()}g / 100",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                } else {
                    val food = selectedFood!!
                    Text(text = food.name, style = MaterialTheme.typography.titleSmall)
                    val baseUnit = if (food.referenceUnit == NutritionReferenceUnit.MILLILITER) "ml" else "g"
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = selectedServing == null,
                            onClick = {
                                selectedServing = null
                                quantityText = "100"
                            },
                            label = { Text(text = baseUnit) },
                        )
                        food.servings.forEach { serving ->
                            FilterChip(
                                selected = selectedServing?.id == serving.id,
                                onClick = {
                                    selectedServing = serving
                                    quantityText = UnitFormatter.formatDecimal(serving.quantity, 1)
                                },
                                label = { Text(text = serving.label) },
                            )
                        }
                    }
                    OutlinedTextField(
                        value = quantityText,
                        onValueChange = { quantityText = it },
                        label = { Text(text = stringResource(id = R.string.nutrition_quantity_label)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        },
        confirmButton = {
            val food = selectedFood
            val qty = quantityText.replace(',', '.').toDoubleOrNull()
            Button(
                onClick = {
                    if (food != null && qty != null && qty > 0.0) {
                        val baseUnit = if (food.referenceUnit == NutritionReferenceUnit.MILLILITER) "ml" else "g"
                        val unit = selectedServing?.unit ?: baseUnit
                        onConfirm(food, qty, unit, selectedServing)
                    }
                },
                enabled = food != null && qty != null && qty > 0.0,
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

@Composable
private fun DuplicateMealDialog(
    recentMeals: List<Meal>,
    onDismiss: () -> Unit,
    onSelectMeal: (Meal) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(id = R.string.nutrition_duplicate_prev_button)) },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 300.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(recentMeals, key = { it.id }) { meal ->
                    val kcal = meal.items.sumOf { it.kcalSnapshot }.roundToInt()
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectMeal(meal) },
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        ),
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = "${DISPLAY_DATE_FORMAT.format(meal.date)} · ${mealTypeLabel(meal.mealType)}",
                                style = MaterialTheme.typography.titleSmall,
                            )
                            Text(
                                text = "${meal.items.size} aliment(s) · $kcal kcal",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(id = R.string.action_close))
            }
        },
    )
}

@Composable
private fun SaveTemplateDialog(
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(id = R.string.nutrition_save_as_template_button)) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(text = stringResource(id = R.string.nutrition_template_name_hint)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(name) },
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

@Composable
fun mealTypeLabel(mealType: MealType): String = when (mealType) {
    MealType.BREAKFAST -> stringResource(id = R.string.nutrition_meal_breakfast)
    MealType.LUNCH -> stringResource(id = R.string.nutrition_meal_lunch)
    MealType.DINNER -> stringResource(id = R.string.nutrition_meal_dinner)
    MealType.SNACK -> stringResource(id = R.string.nutrition_meal_snack)
    MealType.PRE_WORKOUT -> stringResource(id = R.string.nutrition_meal_pre)
    MealType.POST_WORKOUT -> stringResource(id = R.string.nutrition_meal_post)
}

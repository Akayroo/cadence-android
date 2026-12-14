package com.cadence.app.data.local.entity

import androidx.room.Embedded
import androidx.room.Relation

data class FoodWithServings(
    @Embedded
    val food: FoodEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "food_id",
    )
    val servings: List<FoodServingEntity>,
)

data class MealWithItems(
    @Embedded
    val meal: MealEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "meal_id",
    )
    val items: List<MealItemEntity>,
)

data class MealTemplateWithItems(
    @Embedded
    val template: MealTemplateEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "template_id",
    )
    val items: List<MealTemplateItemEntity>,
)

data class RecipeWithIngredients(
    @Embedded
    val recipe: RecipeEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "recipe_id",
    )
    val ingredients: List<RecipeIngredientEntity>,
)

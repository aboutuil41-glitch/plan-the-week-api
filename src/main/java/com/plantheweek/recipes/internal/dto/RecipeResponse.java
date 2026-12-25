package com.plantheweek.recipes.internal.dto;

import java.util.List;

/** What the API returns for a recipe. */
public record RecipeResponse(Long id, String name, int servings, String notes,
		List<IngredientResponse> ingredients) {
}

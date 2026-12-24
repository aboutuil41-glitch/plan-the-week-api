package com.plantheweek.recipes.internal.dto;

/** What the API returns for a recipe. */
public record RecipeResponse(Long id, String name, int servings, String notes) {
}

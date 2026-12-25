package com.plantheweek.recipes.internal.dto;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** What the client sends to create or update a recipe. */
public record RecipeRequest(
		@NotBlank @Size(max = 100) String name,
		@NotNull @Min(1) @Max(100) Integer servings,
		@Size(max = 2000) String notes,
		@NotEmpty @Size(max = 100) List<@NotNull @Valid IngredientRequest> ingredients) {
}

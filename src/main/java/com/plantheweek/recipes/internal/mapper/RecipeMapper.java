package com.plantheweek.recipes.internal.mapper;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.stereotype.Component;

import com.plantheweek.recipes.internal.dto.IngredientRequest;
import com.plantheweek.recipes.internal.dto.IngredientResponse;
import com.plantheweek.recipes.internal.dto.RecipeRequest;
import com.plantheweek.recipes.internal.dto.RecipeResponse;
import com.plantheweek.recipes.internal.entity.Ingredient;
import com.plantheweek.recipes.internal.entity.Recipe;

@Component
public class RecipeMapper {

	public Recipe toEntity(RecipeRequest request) {
		Recipe recipe = new Recipe(request.name().strip(), request.servings(), request.notes());
		recipe.replaceIngredients(toIngredients(request));
		return recipe;
	}

	public void updateEntity(Recipe recipe, RecipeRequest request) {
		recipe.update(request.name().strip(), request.servings(), request.notes());
		recipe.replaceIngredients(toIngredients(request));
	}

	public RecipeResponse toResponse(Recipe recipe) {
		return new RecipeResponse(recipe.getId(), recipe.getName(), recipe.getServings(), recipe.getNotes(),
				recipe.getIngredients().stream().map(this::toResponse).toList());
	}

	private List<Ingredient> toIngredients(RecipeRequest request) {
		return request.ingredients().stream().map(this::toEntity).toList();
	}

	private Ingredient toEntity(IngredientRequest request) {
		String unit = request.unit() == null || request.unit().isBlank() ? null : request.unit().strip();
		return new Ingredient(request.name().strip(), request.amount(), unit);
	}

	private IngredientResponse toResponse(Ingredient ingredient) {
		return new IngredientResponse(ingredient.getName(), withoutExtraZeros(ingredient.getAmount()),
				ingredient.getUnit());
	}

	/** The database returns 200.000; the API shows 200, never 2E+2. */
	private static BigDecimal withoutExtraZeros(BigDecimal amount) {
		BigDecimal stripped = amount.stripTrailingZeros();
		return stripped.scale() < 0 ? stripped.setScale(0) : stripped;
	}
}

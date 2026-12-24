package com.plantheweek.recipes.internal.mapper;

import org.springframework.stereotype.Component;

import com.plantheweek.recipes.internal.dto.RecipeRequest;
import com.plantheweek.recipes.internal.dto.RecipeResponse;
import com.plantheweek.recipes.internal.entity.Recipe;

@Component
public class RecipeMapper {

	public Recipe toEntity(RecipeRequest request) {
		return new Recipe(request.name().strip(), request.servings(), request.notes());
	}

	public void updateEntity(Recipe recipe, RecipeRequest request) {
		recipe.update(request.name().strip(), request.servings(), request.notes());
	}

	public RecipeResponse toResponse(Recipe recipe) {
		return new RecipeResponse(recipe.getId(), recipe.getName(), recipe.getServings(), recipe.getNotes());
	}
}

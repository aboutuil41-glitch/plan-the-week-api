package com.plantheweek.recipes.internal.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.plantheweek.recipes.internal.entity.Recipe;

public interface RecipeRepository extends JpaRepository<Recipe, Long> {
}

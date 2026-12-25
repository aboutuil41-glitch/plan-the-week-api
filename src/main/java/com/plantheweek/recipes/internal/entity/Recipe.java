package com.plantheweek.recipes.internal.entity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.hibernate.annotations.BatchSize;

import com.plantheweek.shared.AuditedEntity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;

// TODO PW-53: add the owner, so users only see and change their own recipes.
@Entity
public class Recipe extends AuditedEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, length = 100)
	private String name;

	@Column(nullable = false)
	private int servings;

	@Column(length = 2000)
	private String notes;

	/** Loaded for up to 100 recipes at once, so a page of recipes needs one extra query, not one each. */
	@OneToMany(mappedBy = "recipe", cascade = CascadeType.ALL, orphanRemoval = true)
	@OrderBy("position")
	@BatchSize(size = 100)
	private List<Ingredient> ingredients = new ArrayList<>();

	protected Recipe() {
	}

	public Recipe(String name, int servings, String notes) {
		this.name = name;
		this.servings = servings;
		this.notes = notes;
	}

	public void update(String name, int servings, String notes) {
		this.name = name;
		this.servings = servings;
		this.notes = notes;
	}

	public void replaceIngredients(List<Ingredient> replacements) {
		ingredients.clear();
		for (Ingredient ingredient : replacements) {
			ingredient.attachTo(this, ingredients.size());
			ingredients.add(ingredient);
		}
	}

	public Long getId() {
		return id;
	}

	public String getName() {
		return name;
	}

	public int getServings() {
		return servings;
	}

	public String getNotes() {
		return notes;
	}

	public List<Ingredient> getIngredients() {
		return Collections.unmodifiableList(ingredients);
	}
}

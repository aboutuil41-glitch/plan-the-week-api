package com.plantheweek.recipes.internal.entity;

import java.math.BigDecimal;

import com.plantheweek.shared.AuditedEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;

@Entity
public class Ingredient extends AuditedEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "recipe_id", nullable = false)
	private Recipe recipe;

	@Column(nullable = false, length = 100)
	private String name;

	@Column(nullable = false, precision = 10, scale = 3)
	private BigDecimal amount;

	/** Null when there is no unit, as in "4 tomatoes". */
	@Column(length = 30)
	private String unit;

	/** Place in the recipe's list, starting at 0. */
	@Column(nullable = false)
	private int position;

	protected Ingredient() {
	}

	public Ingredient(String name, BigDecimal amount, String unit) {
		this.name = name;
		this.amount = amount;
		this.unit = unit;
	}

	void attachTo(Recipe recipe, int position) {
		this.recipe = recipe;
		this.position = position;
	}

	public String getName() {
		return name;
	}

	public BigDecimal getAmount() {
		return amount;
	}

	public String getUnit() {
		return unit;
	}
}

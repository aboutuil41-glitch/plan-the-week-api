package com.plantheweek.recipes.internal.entity;

import com.plantheweek.shared.AuditedEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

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
}

package com.plantheweek.recipes.internal.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/** The unit is optional: "4 tomatoes" has none. */
public record IngredientRequest(
		@NotBlank @Size(max = 100) String name,
		@NotNull @Positive @Digits(integer = 7, fraction = 3) BigDecimal amount,
		@Size(max = 30) String unit) {
}

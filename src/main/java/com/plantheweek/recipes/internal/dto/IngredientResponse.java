package com.plantheweek.recipes.internal.dto;

import java.math.BigDecimal;

public record IngredientResponse(String name, BigDecimal amount, String unit) {
}

package com.plantheweek.recipes.internal.controller;

import java.net.URI;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.plantheweek.recipes.internal.dto.RecipeRequest;
import com.plantheweek.recipes.internal.dto.RecipeResponse;
import com.plantheweek.recipes.internal.service.RecipeService;
import com.plantheweek.shared.PageResponse;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

@RestController
@RequestMapping("/api/recipes")
public class RecipeController {

	private final RecipeService service;

	public RecipeController(RecipeService service) {
		this.service = service;
	}

	@GetMapping
	public PageResponse<RecipeResponse> list(
			@RequestParam(defaultValue = "0") @Min(0) int page,
			@RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
		return service.list(page, size);
	}

	@GetMapping("/{id}")
	public RecipeResponse get(@PathVariable long id) {
		return service.get(id);
	}

	@PostMapping
	public ResponseEntity<RecipeResponse> create(@Valid @RequestBody RecipeRequest request) {
		RecipeResponse recipe = service.create(request);
		return ResponseEntity.created(URI.create("/api/recipes/" + recipe.id())).body(recipe);
	}

	@PutMapping("/{id}")
	public RecipeResponse update(@PathVariable long id, @Valid @RequestBody RecipeRequest request) {
		return service.update(id, request);
	}

	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void delete(@PathVariable long id) {
		service.delete(id);
	}
}

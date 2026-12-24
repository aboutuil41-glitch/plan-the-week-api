package com.plantheweek.recipes.internal.service;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.plantheweek.recipes.internal.dto.RecipeRequest;
import com.plantheweek.recipes.internal.dto.RecipeResponse;
import com.plantheweek.recipes.internal.entity.Recipe;
import com.plantheweek.recipes.internal.mapper.RecipeMapper;
import com.plantheweek.recipes.internal.repository.RecipeRepository;
import com.plantheweek.shared.NotFoundException;
import com.plantheweek.shared.PageResponse;

@Service
@Transactional(readOnly = true)
public class RecipeService {

	private final RecipeRepository recipes;
	private final RecipeMapper mapper;

	public RecipeService(RecipeRepository recipes, RecipeMapper mapper) {
		this.recipes = recipes;
		this.mapper = mapper;
	}

	/** Newest first. */
	public PageResponse<RecipeResponse> list(int page, int size) {
		PageRequest pageRequest = PageRequest.of(page, size, Sort.by("id").descending());
		return PageResponse.of(recipes.findAll(pageRequest).map(mapper::toResponse));
	}

	public RecipeResponse get(long id) {
		return mapper.toResponse(find(id));
	}

	@Transactional
	public RecipeResponse create(RecipeRequest request) {
		return mapper.toResponse(recipes.save(mapper.toEntity(request)));
	}

	/** No save call: JPA writes the changes when the transaction ends. */
	@Transactional
	public RecipeResponse update(long id, RecipeRequest request) {
		Recipe recipe = find(id);
		mapper.updateEntity(recipe, request);
		return mapper.toResponse(recipe);
	}

	@Transactional
	public void delete(long id) {
		recipes.delete(find(id));
	}

	private Recipe find(long id) {
		return recipes.findById(id).orElseThrow(() -> new NotFoundException("Recipe " + id + " was not found."));
	}
}

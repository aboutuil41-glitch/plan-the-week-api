package com.plantheweek.recipes.internal.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.util.List;

import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import com.plantheweek.PostgresTestConfiguration;
import com.plantheweek.recipes.internal.entity.Ingredient;
import com.plantheweek.recipes.internal.entity.Recipe;
import com.plantheweek.recipes.internal.repository.RecipeRepository;

import jakarta.persistence.EntityManagerFactory;

@SpringBootTest
@AutoConfigureMockMvc
@Import(PostgresTestConfiguration.class)
@WithMockUser
class RecipeApiTests {

	private static final String VALID = """
			{"name": "Harira", "servings": 6, "notes": "Soak the chickpeas",
			 "ingredients": [{"name": "Chickpeas", "amount": 200, "unit": "g"},
			                 {"name": "Tomatoes", "amount": 4}]}""";

	@Autowired
	private MockMvc mvc;

	@Autowired
	private RecipeRepository recipes;

	@Autowired
	private JdbcClient jdbc;

	@Autowired
	private EntityManagerFactory entityManagerFactory;

	@BeforeEach
	void removeRecipes() {
		recipes.deleteAll();
	}

	@Test
	void createsARecipe() throws Exception {
		mvc.perform(post("/api/recipes").contentType(MediaType.APPLICATION_JSON).content("""
				{"name": "  Harira ", "servings": 6, "notes": "Soak the chickpeas",
				 "ingredients": [{"name": " Chickpeas ", "amount": 200, "unit": " g "},
				                 {"name": "Tomatoes", "amount": 4, "unit": " "},
				                 {"name": "Oil", "amount": 0.125, "unit": "l"}]}"""))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.name").value("Harira"))
				.andExpect(jsonPath("$.servings").value(6))
				.andExpect(jsonPath("$.notes").value("Soak the chickpeas"))
				.andExpect(content().json("""
						{"ingredients": [{"name": "Chickpeas", "amount": 200, "unit": "g"},
						                 {"name": "Tomatoes", "amount": 4, "unit": null},
						                 {"name": "Oil", "amount": 0.125, "unit": "l"}]}"""))
				.andExpect(result -> {
					Long id = recipes.findAll().get(0).getId();
					jsonPath("$.id").value(id).match(result);
					header().string("Location", "/api/recipes/" + id).match(result);
				});
	}

	@Test
	void listsRecipesNewestFirstInPages() throws Exception {
		save("First");
		save("Second");
		save("Third");

		mvc.perform(get("/api/recipes").param("size", "2"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.items.length()").value(2))
				.andExpect(jsonPath("$.items[0].name").value("Third"))
				.andExpect(jsonPath("$.items[1].name").value("Second"))
				.andExpect(jsonPath("$.totalItems").value(3))
				.andExpect(jsonPath("$.totalPages").value(2));
	}

	@Test
	void readsOneRecipe() throws Exception {
		mvc.perform(get("/api/recipes/{id}", save("Tajine")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.name").value("Tajine"))
				.andExpect(jsonPath("$.ingredients[0].name").value("Salt"));
	}

	/** One query for the recipes and one for all their ingredients, however many recipes there are. */
	@Test
	void listsRecipesWithoutAQueryPerRecipe() throws Exception {
		for (int i = 0; i < 5; i++) {
			save("Recipe " + i);
		}
		Statistics statistics = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
		statistics.setStatisticsEnabled(true);
		statistics.clear();
		try {
			mvc.perform(get("/api/recipes"))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.items[4].ingredients.length()").value(1));
			assertThat(statistics.getPrepareStatementCount()).isEqualTo(2);
		}
		finally {
			statistics.setStatisticsEnabled(false);
		}
	}

	@Test
	void updatesARecipe() throws Exception {
		Long id = save("Soup");

		mvc.perform(put("/api/recipes/{id}", id).contentType(MediaType.APPLICATION_JSON).content(VALID))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.name").value("Harira"));

		Recipe saved = recipes.findById(id).orElseThrow();
		assertThat(saved.getName()).isEqualTo("Harira");
		assertThat(saved.getServings()).isEqualTo(6);
		assertThat(saved.getNotes()).isEqualTo("Soak the chickpeas");

		// The old ingredient is gone, and the new ones keep their order.
		mvc.perform(get("/api/recipes/{id}", id))
				.andExpect(jsonPath("$.ingredients[*].name").value(contains("Chickpeas", "Tomatoes")))
				.andExpect(jsonPath("$.ingredients[0].amount").value(200));
		assertThat(ingredientCount()).isEqualTo(2);
	}

	@Test
	void deletesARecipe() throws Exception {
		Long id = save("Soup");

		mvc.perform(delete("/api/recipes/{id}", id)).andExpect(status().isNoContent());

		assertThat(recipes.existsById(id)).isFalse();
		assertThat(ingredientCount()).isZero();
	}

	@Test
	void listsEveryInvalidField() throws Exception {
		mvc.perform(post("/api/recipes").contentType(MediaType.APPLICATION_JSON).content("""
				{"name": " ", "servings": 0, "notes": "%s",
				 "ingredients": [{"name": "", "amount": 0}, {"name": "Oil", "amount": 1.2345, "unit": "%s"}, null]}""".formatted("x".repeat(2001), "x".repeat(31))))
				.andExpect(status().isBadRequest())
				.andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.errors[*].field").value(containsInAnyOrder("name", "servings", "notes",
						"ingredients[0].name", "ingredients[0].amount", "ingredients[1].amount", "ingredients[1].unit",
						"ingredients[2]")));

		assertThat(recipes.count()).isZero();
	}

	@ParameterizedTest
	@ValueSource(strings = { "{\"name\": \"Soup\", \"servings\": 2}",
			"{\"name\": \"Soup\", \"servings\": 2, \"ingredients\": []}" })
	void requiresAtLeastOneIngredient(String json) throws Exception {
		mvc.perform(post("/api/recipes").contentType(MediaType.APPLICATION_JSON).content(json))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors[*].field").value(contains("ingredients")));
	}

	@ParameterizedTest
	@ValueSource(strings = { "{", "{\"name\": \"Soup\", \"servings\": \"many\"}", "{\"name\": \"Soup\", \"servings\": 2.5}" })
	void rejectsJsonItCannotRead(String json) throws Exception {
		mvc.perform(post("/api/recipes").contentType(MediaType.APPLICATION_JSON).content(json))
				.andExpect(status().isBadRequest())
				.andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));
	}

	@Test
	void rejectsAPageSizeThatIsTooBig() throws Exception {
		mvc.perform(get("/api/recipes").param("size", "101"))
				.andExpect(status().isBadRequest())
				.andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.errors[0].field").value("size"));
	}

	@Test
	void returnsNotFoundForAMissingRecipe() throws Exception {
		long missing = Long.MAX_VALUE;

		mvc.perform(get("/api/recipes/{id}", missing))
				.andExpect(status().isNotFound())
				.andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.detail").value("Recipe " + missing + " was not found."));
		mvc.perform(put("/api/recipes/{id}", missing).contentType(MediaType.APPLICATION_JSON).content(VALID))
				.andExpect(status().isNotFound());
		mvc.perform(delete("/api/recipes/{id}", missing)).andExpect(status().isNotFound());
	}

	private Long save(String name) {
		Recipe recipe = new Recipe(name, 4, null);
		recipe.replaceIngredients(List.of(new Ingredient("Salt", BigDecimal.ONE, "tsp")));
		return recipes.save(recipe).getId();
	}

	private long ingredientCount() {
		return jdbc.sql("SELECT count(*) FROM ingredient").query(Long.class).single();
	}
}

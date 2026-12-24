package com.plantheweek.recipes.internal.entity;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.annotation.Transactional;

import com.plantheweek.PostgresTestConfiguration;
import com.plantheweek.recipes.internal.repository.TagRepository;

import jakarta.persistence.EntityManager;

@SpringBootTest
@Import(PostgresTestConfiguration.class)
@Transactional
class TagTests {

	@Autowired
	private TagRepository tags;

	@Autowired
	private EntityManager entityManager;

	@Test
	void migrationSeedsTheFixedList() {
		assertThat(tags.findAllByOrderById()).extracting(Tag::getName)
				.containsExactly("Vegan", "Vegetarian", "Pescatarian", "Gluten-free", "Lactose-free", "Dairy-free",
						"Nut-free", "Egg-free", "Halal", "Kosher", "Low-carb", "Low-sugar");
	}

	@Test
	void savingAnEntityFillsTheAuditFields() {
		Instant before = Instant.now();
		Tag tag = new Tag("Test only");

		entityManager.persist(tag);
		entityManager.flush();

		assertThat(tag.getCreatedBy()).isEqualTo("system");
		assertThat(tag.getCreatedAt()).isBetween(before, Instant.now());
		assertThat(tag.getUpdatedAt()).isEqualTo(tag.getCreatedAt());
	}
}

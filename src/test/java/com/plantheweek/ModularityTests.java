package com.plantheweek;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;

class ModularityTests {

	private final ApplicationModules modules = ApplicationModules.of(PlanTheWeekApplication.class);

	@Test
	void containsTheSixModulesFromTheSpecPlusShared() {
		assertThat(modules.stream().map(module -> module.getIdentifier().toString()))
				.containsExactlyInAnyOrder("accounts", "recipes", "planner", "shopping", "discover", "moderation",
						"shared");
	}

	/** Fails on cycles between modules, or when one uses another's internal classes. */
	@Test
	void respectsModuleBoundaries() {
		modules.verify();
	}
}

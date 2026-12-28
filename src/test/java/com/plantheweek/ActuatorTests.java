package com.plantheweek;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = { "JWT_SECRET=only-for-tests-only-for-tests-1234", "CORS_ALLOWED_ORIGINS=https://example.com" })
@AutoConfigureMockMvc
@ActiveProfiles("prod")
@Import(PostgresTestConfiguration.class)
class ActuatorTests {

	@Autowired
	private MockMvc mvc;

	@Test
	void healthIsUpWithoutDetailsInProd() throws Exception {
		mvc.perform(get("/actuator/health"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("UP"))
				.andExpect(jsonPath("$.components").doesNotExist());
	}

	@Test
	void environmentIsNotExposed() throws Exception {
		mvc.perform(get("/actuator/env").with(jwt())).andExpect(status().isNotFound());
	}
}

package com.plantheweek.shared;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

class ApiExceptionHandlerTests {

	@Test
	void hidesTheDetailsOfUnexpectedErrors() throws Exception {
		MockMvc mvc = MockMvcBuilders.standaloneSetup(new BrokenController())
				.setControllerAdvice(new ApiExceptionHandler())
				.build();

		mvc.perform(get("/broken"))
				.andExpect(status().isInternalServerError())
				.andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.detail").value("Something went wrong."));
	}

	@RestController
	static class BrokenController {

		@GetMapping("/broken")
		String fail() {
			throw new IllegalStateException("secret detail");
		}
	}
}

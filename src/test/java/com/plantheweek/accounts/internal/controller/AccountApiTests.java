package com.plantheweek.accounts.internal.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import com.plantheweek.PostgresTestConfiguration;
import com.plantheweek.accounts.internal.dto.TokenResponse;

import tools.jackson.databind.json.JsonMapper;

@SpringBootTest
@AutoConfigureMockMvc
@Import(PostgresTestConfiguration.class)
class AccountApiTests {

	private static final String EMAIL = "sara@example.com";
	private static final String PASSWORD = "correct horse";

	@Autowired
	private MockMvc mvc;

	@Autowired
	private JsonMapper json;

	@Autowired
	private JdbcClient jdbc;

	@Autowired
	private JwtEncoder jwtEncoder;

	@Autowired
	private JwtDecoder jwtDecoder;

	@BeforeEach
	void removeUsers() {
		jdbc.sql("DELETE FROM app_user").update();
	}

	@Test
	void signsUpWithoutStoringOrReturningThePassword() throws Exception {
		signUp("Sara@Example.com", PASSWORD)
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.length()").value(3))
				.andExpect(jsonPath("$.id").isNumber())
				.andExpect(jsonPath("$.email").value(EMAIL))
				.andExpect(jsonPath("$.displayName").value("Sara"));

		assertThat(jdbc.sql("SELECT password_hash FROM app_user").query(String.class).single())
				.startsWith("$2").doesNotContain(PASSWORD);
	}

	@Test
	void rejectsAnEmailThatIsAlreadyUsed() throws Exception {
		signUp(EMAIL, PASSWORD);

		signUp("SARA@example.com", PASSWORD)
				.andExpect(status().isConflict())
				.andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));
	}

	@Test
	void rejectsInvalidSignUps() throws Exception {
		send("signup", Map.of("email", "sara", "password", "short", "displayName", " "))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors[*].field")
						.value(containsInAnyOrder("email", "password", "displayName")));
		// 40 characters, but 80 bytes: more than BCrypt can hash.
		signUp(EMAIL, "\u00e9".repeat(40)).andExpect(status().isBadRequest());
	}

	@Test
	void logsInAndUsesTheAccessToken() throws Exception {
		signUp(EMAIL, PASSWORD);
		TokenResponse tokens = logIn();

		Jwt token = jwtDecoder.decode(tokens.accessToken());
		assertThat(Duration.between(token.getIssuedAt(), token.getExpiresAt())).isEqualTo(Duration.ofMinutes(15));
		mvc.perform(get("/api/users/me").header("Authorization", "Bearer " + tokens.accessToken()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.email").value(EMAIL));
	}

	@Test
	void givesTheSameAnswerForAWrongPasswordAndAnUnknownEmail() throws Exception {
		signUp(EMAIL, PASSWORD);

		String wrongPassword = send("login", Map.of("email", EMAIL, "password", "wrong password"))
				.andExpect(status().isUnauthorized())
				.andReturn().getResponse().getContentAsString();
		String unknownEmail = send("login", Map.of("email", "nobody@example.com", "password", PASSWORD))
				.andExpect(status().isUnauthorized())
				.andReturn().getResponse().getContentAsString();

		assertThat(wrongPassword).isEqualTo(unknownEmail).contains("Wrong email or password.");
	}

	@Test
	void eachRefreshTokenWorksOnce() throws Exception {
		signUp(EMAIL, PASSWORD);
		String first = logIn().refreshToken();

		String second = read(refresh(first).andExpect(status().isOk())).refreshToken();

		assertThat(second).isNotEqualTo(first);
		refresh(first).andExpect(status().isUnauthorized());
		refresh(second).andExpect(status().isOk());
		// Only hashes are stored, never the tokens themselves.
		assertThat(jdbc.sql("SELECT count(*) FROM refresh_token WHERE token_hash IN (:tokens)")
				.param("tokens", List.of(first, second)).query(Long.class).single()).isZero();
	}

	@Test
	void refreshTokensExpireAfterSevenDays() throws Exception {
		signUp(EMAIL, PASSWORD);
		String token = logIn().refreshToken();
		Instant expiresAt = jdbc.sql("SELECT expires_at FROM refresh_token").query(java.sql.Timestamp.class).single()
				.toInstant();
		assertThat(Duration.between(Instant.now(), expiresAt))
				.isBetween(Duration.ofDays(7).minusMinutes(1), Duration.ofDays(7));
		jdbc.sql("UPDATE refresh_token SET expires_at = now() - interval '1 minute'").update();

		refresh(token).andExpect(status().isUnauthorized());
	}

	@Test
	void logOutRevokesTheRefreshToken() throws Exception {
		signUp(EMAIL, PASSWORD);
		String token = logIn().refreshToken();

		send("logout", Map.of("refreshToken", token)).andExpect(status().isNoContent());

		refresh(token).andExpect(status().isUnauthorized());
	}

	@Test
	void recipesNeedAValidAccessToken() throws Exception {
		Instant now = Instant.now();
		JwtClaimsSet claims = JwtClaimsSet.builder().subject("1")
				.issuedAt(now.minusSeconds(3600)).expiresAt(now.minusSeconds(1800)).build();
		JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
		String expired = jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();

		mvc.perform(get("/api/recipes"))
				.andExpect(status().isUnauthorized())
				.andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.detail").value("Log in to continue."));
		for (String token : List.of(expired, "not-a-token")) {
			mvc.perform(get("/api/recipes").header("Authorization", "Bearer " + token))
					.andExpect(status().isUnauthorized())
					.andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));
		}
	}

	@Test
	void anExpiredAccessTokenDoesNotBlockARefresh() throws Exception {
		signUp(EMAIL, PASSWORD);

		mvc.perform(post("/api/auth/refresh").header("Authorization", "Bearer expired")
				.contentType(MediaType.APPLICATION_JSON)
				.content(json.writeValueAsString(Map.of("refreshToken", logIn().refreshToken()))))
				.andExpect(status().isOk());
	}

	@Test
	void recordsWhichUserCreatedARecipe() throws Exception {
		signUp(EMAIL, PASSWORD);
		String accessToken = logIn().accessToken();

		mvc.perform(post("/api/recipes").header("Authorization", "Bearer " + accessToken)
				.contentType(MediaType.APPLICATION_JSON).content("""
						{"name": "Audit check", "servings": 1, "ingredients": [{"name": "Salt", "amount": 1}]}"""))
				.andExpect(status().isCreated());

		assertThat(jdbc.sql("SELECT created_by FROM recipe WHERE name = 'Audit check'").query(String.class).list())
				.containsExactly(jwtDecoder.decode(accessToken).getSubject());
	}

	@Test
	void onlyTheWebsiteMayCallTheApiFromABrowser() throws Exception {
		mvc.perform(options("/api/recipes").header("Origin", "http://localhost:4200")
				.header("Access-Control-Request-Method", "GET")
				.header("Access-Control-Request-Headers", "Authorization"))
				.andExpect(status().isOk())
				.andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:4200"));
		mvc.perform(options("/api/recipes").header("Origin", "https://evil.example")
				.header("Access-Control-Request-Method", "GET"))
				.andExpect(status().isForbidden());
	}

	private ResultActions signUp(String email, String password) throws Exception {
		return send("signup", Map.of("email", email, "password", password, "displayName", "Sara"));
	}

	private TokenResponse logIn() throws Exception {
		return read(send("login", Map.of("email", EMAIL, "password", PASSWORD)).andExpect(status().isOk()));
	}

	private ResultActions refresh(String token) throws Exception {
		return send("refresh", Map.of("refreshToken", token));
	}

	private ResultActions send(String path, Map<String, String> body) throws Exception {
		return mvc.perform(post("/api/auth/" + path).contentType(MediaType.APPLICATION_JSON)
				.content(json.writeValueAsString(body)));
	}

	private TokenResponse read(ResultActions result) throws Exception {
		return json.readValue(result.andReturn().getResponse().getContentAsString(), TokenResponse.class);
	}
}

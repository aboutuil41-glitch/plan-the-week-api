package com.plantheweek.accounts.internal.security;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.List;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import com.nimbusds.jose.jwk.source.ImmutableSecret;

import jakarta.servlet.DispatcherType;

@Configuration(proxyBeanMethods = false)
class SecurityConfiguration {

	private static final int KEY_BYTES = 32;

	/** Ignores access tokens, so an expired one cannot block a refresh or a login. */
	@Bean
	@Order(1)
	SecurityFilterChain authEndpoints(HttpSecurity http) throws Exception {
		return stateless(http.securityMatcher("/api/auth/**"))
				.authorizeHttpRequests(requests -> requests.anyRequest().permitAll())
				.build();
	}

	/** Everything else needs an access token, unless it is listed here. */
	@Bean
	@Order(2)
	SecurityFilterChain protectedEndpoints(HttpSecurity http, ProblemDetailSecurityErrors errors) throws Exception {
		return stateless(http)
				.authorizeHttpRequests(requests -> requests
						.dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
						.requestMatchers("/actuator/health/**").permitAll()
						.anyRequest().authenticated())
				.oauth2ResourceServer(server -> server
						.jwt(Customizer.withDefaults())
						.authenticationEntryPoint(errors)
						.accessDeniedHandler(errors))
				.exceptionHandling(handling -> handling
						.authenticationEntryPoint(errors)
						.accessDeniedHandler(errors))
				.build();
	}

	/** No cookies and no sessions, so CSRF attacks have nothing to use. */
	private static HttpSecurity stateless(HttpSecurity http) throws Exception {
		return http
				.csrf(AbstractHttpConfigurer::disable)
				.cors(Customizer.withDefaults())
				.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS));
	}

	/** The websites whose pages may call this API from a browser. */
	@Bean
	CorsConfigurationSource corsConfigurationSource(@Value("${app.cors.allowed-origins}") List<String> origins) {
		CorsConfiguration cors = new CorsConfiguration();
		cors.setAllowedOrigins(origins);
		cors.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE"));
		cors.setAllowedHeaders(List.of("Authorization", "Content-Type"));
		cors.setExposedHeaders(List.of("Location"));
		UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
		source.registerCorsConfiguration("/**", cors);
		return source;
	}

	@Bean
	PasswordEncoder passwordEncoder() {
		return new BCryptPasswordEncoder();
	}

	/** Signs access tokens. Without a secret (dev), each start makes a random key. */
	@Bean
	SecretKey jwtKey(@Value("${app.jwt-secret:#{null}}") String secret) {
		byte[] key;
		if (secret == null) {
			key = new byte[KEY_BYTES];
			new SecureRandom().nextBytes(key);
		}
		else {
			key = secret.getBytes(StandardCharsets.UTF_8);
			if (key.length < KEY_BYTES) {
				throw new IllegalStateException("JWT_SECRET must have at least " + KEY_BYTES + " characters");
			}
		}
		return new SecretKeySpec(key, "HmacSHA256");
	}

	@Bean
	JwtEncoder jwtEncoder(SecretKey jwtKey) {
		return new NimbusJwtEncoder(new ImmutableSecret<>(jwtKey));
	}

	@Bean
	JwtDecoder jwtDecoder(SecretKey jwtKey) {
		return NimbusJwtDecoder.withSecretKey(jwtKey).macAlgorithm(MacAlgorithm.HS256).build();
	}
}

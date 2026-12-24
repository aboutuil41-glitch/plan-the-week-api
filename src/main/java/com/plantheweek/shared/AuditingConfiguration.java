package com.plantheweek.shared;

import java.util.Optional;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.domain.AuditorAware;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

@Configuration(proxyBeanMethods = false)
@EnableJpaAuditing
class AuditingConfiguration {

	// TODO PW-52: return the logged-in user's id once authentication exists.
	@Bean
	AuditorAware<String> auditor() {
		return () -> Optional.of("system");
	}
}

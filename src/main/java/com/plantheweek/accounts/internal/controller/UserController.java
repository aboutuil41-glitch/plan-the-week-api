package com.plantheweek.accounts.internal.controller;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.plantheweek.accounts.internal.dto.UserResponse;
import com.plantheweek.accounts.internal.service.AccountService;

@RestController
@RequestMapping("/api/users")
public class UserController {

	private final AccountService service;

	public UserController(AccountService service) {
		this.service = service;
	}

	@GetMapping("/me")
	public UserResponse me(@AuthenticationPrincipal Jwt token) {
		return service.get(Long.parseLong(token.getSubject()));
	}
}

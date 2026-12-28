package com.plantheweek.accounts.internal.controller;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.plantheweek.accounts.internal.dto.LoginRequest;
import com.plantheweek.accounts.internal.dto.RefreshRequest;
import com.plantheweek.accounts.internal.dto.SignUpRequest;
import com.plantheweek.accounts.internal.dto.TokenResponse;
import com.plantheweek.accounts.internal.dto.UserResponse;
import com.plantheweek.accounts.internal.service.AccountService;

import jakarta.validation.Valid;

/** Open to everyone: these calls come before a user has a valid access token. */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

	private final AccountService service;

	public AuthController(AccountService service) {
		this.service = service;
	}

	@PostMapping("/signup")
	@ResponseStatus(HttpStatus.CREATED)
	public UserResponse signUp(@Valid @RequestBody SignUpRequest request) {
		return service.signUp(request);
	}

	@PostMapping("/login")
	public TokenResponse logIn(@Valid @RequestBody LoginRequest request) {
		return service.logIn(request);
	}

	@PostMapping("/refresh")
	public TokenResponse refresh(@Valid @RequestBody RefreshRequest request) {
		return service.refresh(request.refreshToken());
	}

	/** The access token keeps working until it expires, at most 15 minutes later. */
	@PostMapping("/logout")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void logOut(@Valid @RequestBody RefreshRequest request) {
		service.logOut(request.refreshToken());
	}
}

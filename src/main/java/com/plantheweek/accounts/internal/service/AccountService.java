package com.plantheweek.accounts.internal.service;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.plantheweek.accounts.internal.dto.LoginRequest;
import com.plantheweek.accounts.internal.dto.SignUpRequest;
import com.plantheweek.accounts.internal.dto.TokenResponse;
import com.plantheweek.accounts.internal.dto.UserResponse;
import com.plantheweek.accounts.internal.entity.User;
import com.plantheweek.accounts.internal.mapper.UserMapper;
import com.plantheweek.accounts.internal.repository.UserRepository;
import com.plantheweek.shared.NotFoundException;

@Service
@Transactional
public class AccountService {

	private static final int BCRYPT_MAX_BYTES = 72;

	private final UserRepository users;
	private final UserMapper mapper;
	private final PasswordEncoder passwordEncoder;
	private final TokenService tokens;

	/** Checked when the email is unknown, so both cases take the same time. */
	private final String unknownUserHash;

	public AccountService(UserRepository users, UserMapper mapper, PasswordEncoder passwordEncoder,
			TokenService tokens) {
		this.users = users;
		this.mapper = mapper;
		this.passwordEncoder = passwordEncoder;
		this.tokens = tokens;
		this.unknownUserHash = passwordEncoder.encode("no such user");
	}

	public UserResponse signUp(SignUpRequest request) {
		// BCrypt counts bytes, and accents or emoji take more than one.
		if (request.password().getBytes(StandardCharsets.UTF_8).length > BCRYPT_MAX_BYTES) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The password is too long.");
		}
		String email = normalize(request.email());
		if (users.existsByEmail(email)) {
			throw emailTaken();
		}
		User user = new User(email, passwordEncoder.encode(request.password()), request.displayName().strip());
		try {
			return mapper.toResponse(users.saveAndFlush(user));
		}
		catch (DataIntegrityViolationException exception) {
			// Someone signed up with the same email a moment ago.
			throw emailTaken();
		}
	}

	public TokenResponse logIn(LoginRequest request) {
		User user = users.findByEmail(normalize(request.email())).orElse(null);
		String hash = user == null ? unknownUserHash : user.getPasswordHash();
		boolean passwordMatches = passwordEncoder.matches(request.password(), hash);
		if (user == null || !passwordMatches) {
			throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Wrong email or password.");
		}
		return tokens.issue(user);
	}

	public TokenResponse refresh(String refreshToken) {
		return tokens.rotate(refreshToken).orElseThrow(
				() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "The session has ended. Log in again."));
	}

	public void logOut(String refreshToken) {
		tokens.revoke(refreshToken);
	}

	@Transactional(readOnly = true)
	public UserResponse get(long id) {
		return users.findById(id).map(mapper::toResponse)
				.orElseThrow(() -> new NotFoundException("This account no longer exists."));
	}

	private static String normalize(String email) {
		return email.strip().toLowerCase(Locale.ROOT);
	}

	private static ResponseStatusException emailTaken() {
		return new ResponseStatusException(HttpStatus.CONFLICT, "An account with this email already exists.");
	}
}

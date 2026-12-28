package com.plantheweek.accounts.internal.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;

import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.plantheweek.accounts.internal.dto.TokenResponse;
import com.plantheweek.accounts.internal.entity.RefreshToken;
import com.plantheweek.accounts.internal.entity.User;
import com.plantheweek.accounts.internal.repository.RefreshTokenRepository;

/** Creates and revokes the two tokens a logged-in user holds. */
@Service
@Transactional
public class TokenService {

	private static final Duration ACCESS_TOKEN_LIFETIME = Duration.ofMinutes(15);

	private static final Duration REFRESH_TOKEN_LIFETIME = Duration.ofDays(7);

	private final RefreshTokenRepository refreshTokens;
	private final JwtEncoder jwtEncoder;
	private final SecureRandom random = new SecureRandom();

	public TokenService(RefreshTokenRepository refreshTokens, JwtEncoder jwtEncoder) {
		this.refreshTokens = refreshTokens;
		this.jwtEncoder = jwtEncoder;
	}

	public TokenResponse issue(User user) {
		Instant now = Instant.now();
		refreshTokens.deleteExpired(user, now);
		String refreshToken = randomToken();
		refreshTokens.save(new RefreshToken(user, hash(refreshToken), now.plus(REFRESH_TOKEN_LIFETIME)));
		return new TokenResponse(accessToken(user, now), ACCESS_TOKEN_LIFETIME.toSeconds(), refreshToken);
	}

	/** Swaps a valid refresh token for a new pair. Each refresh token works once. */
	public Optional<TokenResponse> rotate(String refreshToken) {
		String hash = hash(refreshToken);
		if (refreshTokens.revokeIfValid(hash, Instant.now()) == 0) {
			return Optional.empty();
		}
		return refreshTokens.findByTokenHash(hash).map(RefreshToken::getUser).map(this::issue);
	}

	public void revoke(String refreshToken) {
		refreshTokens.revokeIfValid(hash(refreshToken), Instant.now());
	}

	private String accessToken(User user, Instant now) {
		JwtClaimsSet claims = JwtClaimsSet.builder()
				.subject(user.getId().toString())
				.issuedAt(now)
				.expiresAt(now.plus(ACCESS_TOKEN_LIFETIME))
				.build();
		JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
		return jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
	}

	private String randomToken() {
		byte[] bytes = new byte[32];
		random.nextBytes(bytes);
		return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
	}

	/** SHA-256 is enough here: unlike a password, the token is long and random. */
	private static String hash(String token) {
		try {
			byte[] digest = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
			return HexFormat.of().formatHex(digest);
		}
		catch (NoSuchAlgorithmException exception) {
			throw new IllegalStateException(exception);
		}
	}
}

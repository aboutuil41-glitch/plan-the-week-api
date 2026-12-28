package com.plantheweek.accounts.internal.repository;

import java.time.Instant;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import com.plantheweek.accounts.internal.entity.RefreshToken;
import com.plantheweek.accounts.internal.entity.User;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {

	Optional<RefreshToken> findByTokenHash(String tokenHash);

	/**
	 * Returns 1 if the token was still valid, otherwise 0. One statement, so two
	 * requests sent at the same moment cannot both use the token.
	 */
	@Modifying
	@Query("""
			update RefreshToken t set t.revoked = true, t.updatedAt = :now
			where t.tokenHash = :tokenHash and t.revoked = false and t.expiresAt > :now""")
	int revokeIfValid(String tokenHash, Instant now);

	@Modifying
	@Query("delete from RefreshToken t where t.user = :user and t.expiresAt <= :now")
	void deleteExpired(User user, Instant now);
}

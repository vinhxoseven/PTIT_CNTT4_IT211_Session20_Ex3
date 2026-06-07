package com.example.inventory.repository;

import com.example.inventory.entity.UserToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface UserTokenRepository extends JpaRepository<UserToken, Long> {

    Optional<UserToken> findByRefreshToken(String refreshToken);

    @Query("SELECT t FROM UserToken t WHERE t.user.id = :userId AND t.isRevoked = false AND t.isExpired = false")
    List<UserToken> findAllActiveTokensByUserId(Long userId);

    // Dùng để kiểm tra trong JwtAuthFilter: access token hợp lệ khi user còn session active
    @Query("SELECT COUNT(t) > 0 FROM UserToken t WHERE t.user.username = :username AND t.isRevoked = false AND t.isExpired = false")
    boolean existsActiveTokenByUsername(String username);
}

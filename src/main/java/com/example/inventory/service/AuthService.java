package com.example.inventory.service;

import com.example.inventory.dto.AuthDTOs.*;
import com.example.inventory.dto.ResponseDTOs.*;
import com.example.inventory.entity.AppUser;
import com.example.inventory.entity.UserToken;
import com.example.inventory.exception.InvalidTokenException;
import com.example.inventory.repository.UserRepository;
import com.example.inventory.repository.UserTokenRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final UserTokenRepository tokenRepository;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public TokenResponse register(RegisterRequest request) {
        AppUser user = AppUser.builder()
                .username(request.getUsername())
                .password(passwordEncoder.encode(request.getPassword()))
                .email(request.getEmail())
                .build();
        userRepository.save(user);
        return generateAndSaveTokens(user);
    }

    @Transactional
    public TokenResponse login(LoginRequest request) {
        // Xác thực username/password - ném exception nếu sai
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getUsername(), request.getPassword())
        );

        AppUser user = userRepository.findByUsername(request.getUsername())
                .orElseThrow(() -> new RuntimeException("User not found"));

        // Thu hồi tất cả token cũ trước khi cấp token mới
        revokeAllUserTokens(user);

        return generateAndSaveTokens(user);
    }

    @Transactional
    public AccessTokenResponse refreshToken(RefreshTokenRequest request) {
        String refreshToken = request.getRefreshToken();

        UserToken storedToken = tokenRepository.findByRefreshToken(refreshToken)
                .orElseThrow(() -> new InvalidTokenException("Refresh token không tồn tại trong hệ thống"));

        if (storedToken.isRevoked() || storedToken.isExpired()) {
            throw new InvalidTokenException("Refresh token đã bị thu hồi hoặc hết hạn");
        }

        if (jwtService.isTokenExpired(refreshToken)) {
            storedToken.setExpired(true);
            tokenRepository.save(storedToken);
            throw new InvalidTokenException("Refresh token đã hết hạn");
        }

        AppUser user = storedToken.getUser();
        String newAccessToken = jwtService.generateAccessToken(user);

        return AccessTokenResponse.builder()
                .accessToken(newAccessToken)
                .build();
    }

    @Transactional
    public MessageResponse logout(String username) {
        AppUser user = userRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("User not found"));

        // Đánh dấu isRevoked = true cho TẤT CẢ token active của user
        List<UserToken> activeTokens = tokenRepository.findAllActiveTokensByUserId(user.getId());
        activeTokens.forEach(token -> token.setRevoked(true));
        tokenRepository.saveAll(activeTokens);

        return MessageResponse.builder()
                .message("Đăng xuất thành công. " + activeTokens.size() + " token đã bị thu hồi.")
                .build();
    }

    // ========== PRIVATE HELPERS ==========

    private TokenResponse generateAndSaveTokens(AppUser user) {
        String accessToken = jwtService.generateAccessToken(user);
        String refreshToken = jwtService.generateRefreshToken(user);

        UserToken userToken = UserToken.builder()
                .refreshToken(refreshToken)
                .isRevoked(false)
                .isExpired(false)
                .user(user)
                .build();
        tokenRepository.save(userToken);

        return TokenResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .build();
    }

    private void revokeAllUserTokens(AppUser user) {
        List<UserToken> activeTokens = tokenRepository.findAllActiveTokensByUserId(user.getId());
        activeTokens.forEach(token -> token.setRevoked(true));
        tokenRepository.saveAll(activeTokens);
    }
}

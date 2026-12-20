package com.navaneeth.multitenantgstplatform.feature.authentication.service;

import org.springframework.transaction.annotation.Transactional;
import com.navaneeth.multitenantgstplatform.common.exception.InvalidCredentialsException;
import com.navaneeth.multitenantgstplatform.common.exception.UserInactiveException;
import com.navaneeth.multitenantgstplatform.feature.authentication.dto.LoginRequest;
import com.navaneeth.multitenantgstplatform.feature.authentication.dto.LoginResponse;
import com.navaneeth.multitenantgstplatform.feature.authentication.dto.UserResponse;
import com.navaneeth.multitenantgstplatform.feature.authentication.entity.User;
import com.navaneeth.multitenantgstplatform.feature.authentication.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;

    public AuthServiceImpl(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            RefreshTokenService refreshTokenService
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.refreshTokenService = refreshTokenService;
    }

    @Override
    @Transactional
    public LoginResponse login(LoginRequest request) {

        User user = userRepository
                .findByEmail(User.normalizeEmail(request.getEmail()))
                .orElseThrow(() ->
                        new InvalidCredentialsException("Invalid email or password")
                );

        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new InvalidCredentialsException("Invalid email or password");
        }

        if (!user.canAccessPlatform()) {
            throw new UserInactiveException("This account is inactive");
        }

        return createResponse(user);
    }

    @Override
    @Transactional
    public LoginResponse refresh(String refreshToken) {
        return createResponse(refreshTokenService.consume(refreshToken));
    }

    @Override
    public void logout(String refreshToken) {
        refreshTokenService.revoke(refreshToken);
    }

    private LoginResponse createResponse(User user) {

        return LoginResponse.builder()
                .accessToken(jwtService.generateAccessToken(user))
                .refreshToken(refreshTokenService.issue(user))
                .tokenType("Bearer")
                .expiresIn(jwtService.getAccessTokenExpiration() / 1000)
                .user(
                        UserResponse.builder()
                                .id(user.getId())
                                .name(user.getName())
                                .email(user.getEmail())
                                .username(user.getUsername())
                                .active(user.getActive())
                                .build()
                )
                .build();
    }
}
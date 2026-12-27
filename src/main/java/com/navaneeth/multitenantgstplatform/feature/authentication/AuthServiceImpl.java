package com.navaneeth.multitenantgstplatform.feature.authentication;

import org.springframework.transaction.annotation.Transactional;
import com.navaneeth.multitenantgstplatform.common.exception.InvalidCredentialsException;
import com.navaneeth.multitenantgstplatform.common.exception.UserInactiveException;
import com.navaneeth.multitenantgstplatform.feature.authentication.dto.LoginRequest;
import com.navaneeth.multitenantgstplatform.feature.authentication.dto.LoginResponse;
import com.navaneeth.multitenantgstplatform.feature.user.dto.UserResponse;
import com.navaneeth.multitenantgstplatform.feature.user.User;
import com.navaneeth.multitenantgstplatform.feature.user.UserRepository;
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

    private LoginResponse createResponse(User found) {

        User user = userRepository.findByIdWithPermissions(found.getId()).orElseThrow();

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
                                .tenantId(user.isPlatformAdmin() ? null : user.getTenant().getId())
                                .tenantName(user.isPlatformAdmin() ? null : user.getTenant().getName())
                                .build()
                )
                .permissions(user.permissions())
                .build();
    }
}
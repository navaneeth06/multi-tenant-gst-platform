package com.navaneeth.multitenantgstplatform.feature.authentication.security;

import org.springframework.security.core.authority.SimpleGrantedAuthority;
import com.navaneeth.multitenantgstplatform.feature.authentication.repository.UserRepository;
import com.navaneeth.multitenantgstplatform.feature.authentication.entity.User;
import com.navaneeth.multitenantgstplatform.common.exception.InvalidTokenException;
import com.navaneeth.multitenantgstplatform.feature.authentication.dto.JwtTokenData;
import com.navaneeth.multitenantgstplatform.feature.authentication.service.JwtService;
import io.micrometer.common.lang.NonNull;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final UserRepository userRepository;

    public JwtAuthenticationFilter(JwtService jwtService, UserRepository userRepository) {
        this.jwtService = jwtService;
        this.userRepository = userRepository;
    }

    // Loaded from the database so role changes and deactivation apply immediately.
    private UsernamePasswordAuthenticationToken createAuthentication(JwtTokenData tokenData) {

        User user = userRepository.findByIdWithPermissions(tokenData.userId())
                .filter(User::canAccessPlatform)
                .orElseThrow(() -> new InvalidTokenException("User is no longer active"));

        JwtAuthentication principal = new JwtAuthentication(
                user.getId(),
                user.getUsername(),
                user.isPlatformAdmin() ? null : user.getTenant().getId()
        );

        return new UsernamePasswordAuthenticationToken(principal, null, authoritiesOf(user));
    }

    private List<SimpleGrantedAuthority> authoritiesOf(User user) {

        if (user.isPlatformAdmin()) {
            return List.of(new SimpleGrantedAuthority("ROLE_PLATFORM_ADMIN"));
        }

        return user.getRoles().stream()
                .flatMap(role -> role.getPermissions().stream())
                .map(permission -> permission.getModule().getSlug() + ":" + permission.getAction())
                .distinct()
                .map(SimpleGrantedAuthority::new)
                .toList();
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return request.getServletPath().equals("/api/v1/auth/login");
    }

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain
    ) throws ServletException, IOException {

        String authorizationHeader = request.getHeader("Authorization");

        // No JWT → continue as anonymous
        if (authorizationHeader == null || !authorizationHeader.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);
            return;
        }

        String token = authorizationHeader.substring(7);

        try {
            JwtTokenData tokenData = jwtService.extractTokenData(token);

            UsernamePasswordAuthenticationToken authentication = createAuthentication(tokenData);

            SecurityContextHolder.getContext().setAuthentication(authentication);

        } catch (InvalidTokenException exception) {
            SecurityContextHolder.clearContext();
        }

        filterChain.doFilter(request, response);
    }
}
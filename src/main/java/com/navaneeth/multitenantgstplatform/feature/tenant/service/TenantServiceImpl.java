package com.navaneeth.multitenantgstplatform.feature.tenant.service;

import com.navaneeth.multitenantgstplatform.feature.authorization.repository.PermissionRepository;
import com.navaneeth.multitenantgstplatform.feature.authorization.repository.RoleRepository;
import com.navaneeth.multitenantgstplatform.feature.authorization.entity.Role;
import com.navaneeth.multitenantgstplatform.feature.authentication.repository.UserRepository;
import com.navaneeth.multitenantgstplatform.feature.authentication.entity.User;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import java.util.Set;
import java.util.HashSet;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import com.navaneeth.multitenantgstplatform.common.exception.AppException;
import com.navaneeth.multitenantgstplatform.feature.tenant.dto.CreateTenantRequest;
import com.navaneeth.multitenantgstplatform.feature.tenant.dto.TenantResponse;
import com.navaneeth.multitenantgstplatform.feature.tenant.dto.UpdateTenantRequest;
import com.navaneeth.multitenantgstplatform.feature.tenant.entity.Tenant;
import com.navaneeth.multitenantgstplatform.feature.tenant.mapper.TenantMapper;
import com.navaneeth.multitenantgstplatform.feature.tenant.repository.TenantRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TenantServiceImpl implements TenantService {
    private final TenantRepository tenantRepository;
    private final TenantMapper tenantMapper;
    private final RoleRepository roleRepository;
    private final PermissionRepository permissionRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public List<TenantResponse> getAllTenants() {

        List<Tenant> tenants = tenantRepository.findAll();

        return tenants.stream()
                .map(tenant -> TenantResponse.builder()
                        .id(tenant.getId())
                        .name(tenant.getName())
                        .slug(tenant.getSlug())
                        .gstin(tenant.getGstin())
                        .email(tenant.getEmail())
                        .phone(tenant.getPhone())
                        .active(tenant.getActive())
                        .build())
                .toList();
    }

    @Override
    @Transactional
    public TenantResponse createTenant(CreateTenantRequest request) {

        String adminEmail = User.normalizeEmail(request.getAdmin().email());
        if (userRepository.existsByEmail(adminEmail)) {
            throw new AppException("Email already in use", HttpStatus.CONFLICT);
        }

        Tenant tenant = Tenant.builder()
                .name(request.getName())
                .slug(request.getSlug())
                .email(request.getEmail())
                .phone(request.getPhone())
                .active(true)
                .build();

        Tenant savedTenant = tenantRepository.save(tenant);

        createFirstAdmin(savedTenant, request.getAdmin(), adminEmail);

        return tenantMapper.toResponse(savedTenant);
    }

    private void createFirstAdmin(Tenant tenant, CreateTenantRequest.Admin admin, String email) {

        Role adminRole = roleRepository.save(
                Role.builder()
                        .tenant(tenant)
                        .name("Admin")
                        .slug("admin")
                        .description("Full access to this business")
                        .permissions(new HashSet<>(permissionRepository.findAll()))
                        .build()
        );

        userRepository.save(
                User.builder()
                        .tenant(tenant)
                        .name(admin.name())
                        .email(email)
                        .username(email)
                        .password(passwordEncoder.encode(admin.password()))
                        .roles(new HashSet<>(Set.of(adminRole)))
                        .build()
        );
    }

    @Override
    public TenantResponse updateTenant(UUID id, UpdateTenantRequest request) {
        Tenant tenant = tenantRepository.findById(id)
                .orElseThrow(() -> new AppException("Tenant not found", HttpStatus.NOT_FOUND));

        tenantMapper.updateTenant(request, tenant);

        tenant.setUpdatedAt(LocalDateTime.now());

        tenantRepository.save(tenant);

        return tenantMapper.toResponse(tenant);
    }

    @Override
    public TenantResponse toggleTenantStatus(UUID id) {

        Tenant tenant = tenantRepository.findById(id)
                .orElseThrow(() -> new AppException("Tenant not found", HttpStatus.NOT_FOUND));

        tenant.setActive(!tenant.getActive());

        Tenant updatedTenant = tenantRepository.save(tenant);

        return tenantMapper.toResponse(updatedTenant);
    }
}

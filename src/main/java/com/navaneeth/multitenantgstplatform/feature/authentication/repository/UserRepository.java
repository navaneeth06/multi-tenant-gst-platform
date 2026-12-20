package com.navaneeth.multitenantgstplatform.feature.authentication.repository;

import com.navaneeth.multitenantgstplatform.feature.authentication.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UserRepository extends JpaRepository<User, UUID> {


    Optional<User> findByEmail(String email);

    boolean existsByTenantIsNull();

    boolean existsByEmail(String email);

    @Query("""
            SELECT u
            FROM User u
            LEFT JOIN FETCH u.tenant
            LEFT JOIN FETCH u.roles r
            LEFT JOIN FETCH r.permissions p
            LEFT JOIN FETCH p.module
            WHERE u.id = :id
            """)
    Optional<User> findByIdWithPermissions(UUID id);

    Optional<User> findByIdAndTenantId(UUID id, UUID tenantId);

    @Query("""
            SELECT DISTINCT u
            FROM User u
            LEFT JOIN FETCH u.roles
            LEFT JOIN FETCH u.branchAccess ba
            LEFT JOIN FETCH ba.branch
            WHERE u.tenant.id = :tenantId
            """)
    List<User> findAllByTenantIdWithDetails(UUID tenantId);
}
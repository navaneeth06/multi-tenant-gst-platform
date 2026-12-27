package com.navaneeth.multitenantgstplatform.feature.customer;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface CustomerRepository extends JpaRepository<Customer, UUID> {

    Optional<Customer> findByIdAndTenantId(UUID id, UUID tenantId);

    @EntityGraph(attributePaths = "state")
    @Query("""
            SELECT c FROM Customer c
            WHERE c.tenant.id = :tenantId
              AND (LOWER(c.name) LIKE :search OR LOWER(c.email) LIKE :search OR c.phone LIKE :search)
            """)
    Page<Customer> search(@Param("tenantId") UUID tenantId, @Param("search") String search, Pageable pageable);
}
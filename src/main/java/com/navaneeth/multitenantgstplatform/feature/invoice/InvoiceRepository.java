package com.navaneeth.multitenantgstplatform.feature.invoice;

import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface InvoiceRepository extends JpaRepository<Invoice, UUID> {

    Optional<Invoice> findByIdAndTenantId(UUID id, UUID tenantId);

    Optional<Invoice> findByTenantIdAndIdempotencyKey(UUID tenantId, String idempotencyKey);

    @EntityGraph(attributePaths = {"branch", "customer"})
    @Query("""
            SELECT i FROM Invoice i
            WHERE i.tenant.id = :tenantId
              AND i.branch.id IN (
                  SELECT a.branch.id FROM UserBranchAccess a WHERE a.user.id = :userId
              )
              AND (:branchId IS NULL OR i.branch.id = :branchId)
              AND (LOWER(i.invoiceNumber) LIKE :search OR LOWER(i.customer.name) LIKE :search)
            """)
    Page<Invoice> search(
            @Param("tenantId") UUID tenantId,
            @Param("userId") UUID userId,
            @Param("branchId") UUID branchId,
            @Param("search") String search,
            Pageable pageable
    );
}
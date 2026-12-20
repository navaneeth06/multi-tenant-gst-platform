package com.navaneeth.multitenantgstplatform.feature.invoice.repository;

import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.Query;
import com.navaneeth.multitenantgstplatform.feature.invoice.entity.Invoice;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface InvoiceRepository extends JpaRepository<Invoice, UUID> {

    Optional<Invoice> findByIdAndTenantId(UUID id, UUID tenantId);

    Optional<Invoice> findByTenantIdAndIdempotencyKey(UUID tenantId, String idempotencyKey);

    List<Invoice> findByTenantIdAndBranchId(UUID tenantId, UUID branchId);

    @Query("""
            SELECT i FROM Invoice i
            WHERE i.tenant.id = :tenantId
              AND i.branch.id IN (
                  SELECT a.branch.id FROM UserBranchAccess a WHERE a.user.id = :userId
              )
            """)
    List<Invoice> findByTenantIdAndAccessibleTo(
            @Param("tenantId") UUID tenantId,
            @Param("userId") UUID userId
    );
}
package com.navaneeth.multitenantgstplatform.feature.invoice.repository;

import com.navaneeth.multitenantgstplatform.feature.invoice.entity.Invoice;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface InvoiceRepository extends JpaRepository<Invoice, UUID> {

    Optional<Invoice> findByIdAndTenantId(UUID id, UUID tenantId);

    Optional<Invoice> findByTenantIdAndIdempotencyKey(UUID tenantId, String idempotencyKey);

    List<Invoice> findByTenantIdAndBranchId(UUID tenantId, UUID branchId);

    List<Invoice> findByTenantId(UUID tenantId);
}
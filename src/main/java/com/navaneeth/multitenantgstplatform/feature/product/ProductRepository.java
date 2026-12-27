package com.navaneeth.multitenantgstplatform.feature.product;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface ProductRepository extends JpaRepository<Product, UUID> {

    Optional<Product> findByIdAndTenantId(UUID id, UUID tenantId);

    boolean existsByTenantIdAndSku(UUID tenantId, String sku);

    boolean existsByTenantIdAndSkuAndIdNot(UUID tenantId, String sku, UUID id);

    @EntityGraph(attributePaths = {"hsnCode", "gstRate", "unit"})
    @Query("""
            SELECT p FROM Product p
            WHERE p.tenant.id = :tenantId
              AND (:activeOnly = false OR p.active = true)
              AND (LOWER(p.name) LIKE :search OR LOWER(p.sku) LIKE :search)
            """)
    Page<Product> search(
            @Param("tenantId") UUID tenantId,
            @Param("search") String search,
            @Param("activeOnly") boolean activeOnly,
            Pageable pageable
    );
}
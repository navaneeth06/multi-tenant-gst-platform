package com.navaneeth.multitenantgstplatform.feature.invoice.repository;

import com.navaneeth.multitenantgstplatform.feature.invoice.entity.GstInvoiceCounter;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface GstInvoiceCounterRepository
        extends JpaRepository<GstInvoiceCounter, GstInvoiceCounter.GstInvoiceCounterId> {

    /**
     * Makes sure there is a row to lock. Concurrent first invoices are safe:
     * the losing insert waits for the winner, then does nothing.
     */
    @Modifying
    @Query(value = """
            INSERT INTO gst_invoice_counters (gst_registration_id, financial_year, last_invoice_number)
            VALUES (:gstRegistrationId, :financialYear, 0)
            ON CONFLICT (gst_registration_id, financial_year) DO NOTHING
            """, nativeQuery = true)
    void createIfAbsent(
            @Param("gstRegistrationId") UUID gstRegistrationId,
            @Param("financialYear") String financialYear
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT c FROM GstInvoiceCounter c
            WHERE c.gstRegistration.id = :gstRegistrationId AND c.financialYear = :financialYear
            """)
    Optional<GstInvoiceCounter> findForUpdate(
            @Param("gstRegistrationId") UUID gstRegistrationId,
            @Param("financialYear") String financialYear
    );
}
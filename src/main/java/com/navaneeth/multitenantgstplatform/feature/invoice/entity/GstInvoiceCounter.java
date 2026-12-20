package com.navaneeth.multitenantgstplatform.feature.invoice.entity;

import com.navaneeth.multitenantgstplatform.feature.gstregistration.entity.GSTRegistration;
import jakarta.persistence.*;
import lombok.*;

import java.io.Serializable;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "gst_invoice_counters")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@IdClass(GstInvoiceCounter.GstInvoiceCounterId.class)
public class GstInvoiceCounter {

    @Id
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "gst_registration_id")
    private GSTRegistration gstRegistration;

    @Id
    @Column(name = "financial_year", length = 9)
    private String financialYear;

    @Column(name = "last_invoice_number", nullable = false)
    private int lastInvoiceNumber;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    public static class GstInvoiceCounterId implements Serializable {
        private UUID gstRegistration;
        private String financialYear;

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof GstInvoiceCounterId that)) return false;
            return Objects.equals(gstRegistration, that.gstRegistration) && Objects.equals(financialYear, that.financialYear);
        }

        @Override
        public int hashCode() {
            return Objects.hash(gstRegistration, financialYear);
        }
    }
}
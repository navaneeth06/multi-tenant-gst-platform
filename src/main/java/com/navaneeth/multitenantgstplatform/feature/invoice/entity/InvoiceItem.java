package com.navaneeth.multitenantgstplatform.feature.invoice.entity;

import com.navaneeth.multitenantgstplatform.feature.product.entity.Product;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "invoice_items")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class InvoiceItem {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "invoice_id", nullable = false)
    private Invoice invoice;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @Column(nullable = false, precision = 18, scale = 4)
    private BigDecimal quantity;

    // Snapshotted at invoice creation time — deliberately NOT looked up live
    // from the product. A historical invoice must always show the price/rate
    // legally in effect when it was issued, even if the product record
    // changes later.
    @Column(name = "unit_price", nullable = false, precision = 18, scale = 2)
    private BigDecimal unitPrice;

    @Column(name = "gst_rate", nullable = false, precision = 5, scale = 2)
    private BigDecimal gstRate;

    @Column(name = "line_subtotal", nullable = false, precision = 18, scale = 2)
    private BigDecimal lineSubtotal;

    @Column(name = "line_cgst", nullable = false, precision = 18, scale = 2)
    @Builder.Default
    private BigDecimal lineCgst = BigDecimal.ZERO;

    @Column(name = "line_sgst", nullable = false, precision = 18, scale = 2)
    @Builder.Default
    private BigDecimal lineSgst = BigDecimal.ZERO;

    @Column(name = "line_igst", nullable = false, precision = 18, scale = 2)
    @Builder.Default
    private BigDecimal lineIgst = BigDecimal.ZERO;

    @Column(name = "line_total", nullable = false, precision = 18, scale = 2)
    private BigDecimal lineTotal;
}
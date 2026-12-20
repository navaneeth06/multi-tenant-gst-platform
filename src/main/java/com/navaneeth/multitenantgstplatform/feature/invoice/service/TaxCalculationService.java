package com.navaneeth.multitenantgstplatform.feature.invoice.service;

import com.navaneeth.multitenantgstplatform.feature.invoice.entity.Invoice;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.UUID;

/**
 * Pure business logic — no repositories, no database access. Computes tax
 * per line item and rolls the results up to invoice-level totals.
 * <p>
 * Rounding convention: HALF_UP to 2 decimal places on every individual
 * figure (line-level and total-level), applied consistently everywhere
 * money is computed. This is documented explicitly because inconsistent
 * rounding is the classic source of "invoice total doesn't match the sum
 * of its line items by one paisa" bugs.
 */
@Service
public class TaxCalculationService {

    private static final int SCALE = 2;
    private static final RoundingMode ROUNDING = RoundingMode.HALF_UP;
    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);
    private static final BigDecimal TWO = BigDecimal.valueOf(2);

    /**
     * Compares the customer's state to the invoice's BRANCH's registration's
     * state — never the tenant's, since a tenant has no single state, only
     * its branches (via their registrations) do.
     */
    public Invoice.TaxType determineTaxType(UUID customerStateId, UUID branchStateId) {
        return customerStateId.equals(branchStateId)
                ? Invoice.TaxType.INTRA_STATE
                : Invoice.TaxType.INTER_STATE;
    }

    public LineItemTax calculateLineItem(
            BigDecimal quantity,
            BigDecimal unitPrice,
            BigDecimal gstRate,
            Invoice.TaxType taxType
    ) {
        BigDecimal lineSubtotal = quantity.multiply(unitPrice).setScale(SCALE, ROUNDING);

        BigDecimal lineCgst = BigDecimal.ZERO;
        BigDecimal lineSgst = BigDecimal.ZERO;
        BigDecimal lineIgst = BigDecimal.ZERO;

        if (taxType == Invoice.TaxType.INTRA_STATE) {
            BigDecimal halfTax = lineSubtotal
                    .multiply(gstRate)
                    .divide(TWO, 10, ROUNDING)   // extra precision mid-calculation, rounded down to SCALE at the end
                    .divide(HUNDRED, SCALE, ROUNDING);
            lineCgst = halfTax;
            lineSgst = halfTax;
        } else {
            lineIgst = lineSubtotal
                    .multiply(gstRate)
                    .divide(HUNDRED, SCALE, ROUNDING);
        }

        BigDecimal lineTotal = lineSubtotal.add(lineCgst).add(lineSgst).add(lineIgst);

        return new LineItemTax(lineSubtotal, lineCgst, lineSgst, lineIgst, lineTotal);
    }

    /**
     * Rolls up a list of already-computed line items into invoice-level
     * totals. Deliberately sums the already-rounded line-level figures
     * rather than recomputing from raw inputs — this guarantees the
     * invoice total is always exactly the sum of its visible line items,
     * which is the property a human checking the math will expect.
     */
    public InvoiceTax calculateInvoiceTotals(List<LineItemTax> lineItems, Invoice.TaxType taxType) {

        BigDecimal subtotal = sum(lineItems, LineItemTax::lineSubtotal);
        BigDecimal totalCgst = sum(lineItems, LineItemTax::lineCgst);
        BigDecimal totalSgst = sum(lineItems, LineItemTax::lineSgst);
        BigDecimal totalIgst = sum(lineItems, LineItemTax::lineIgst);
        BigDecimal grandTotal = subtotal.add(totalCgst).add(totalSgst).add(totalIgst);

        return new InvoiceTax(taxType, subtotal, totalCgst, totalSgst, totalIgst, grandTotal);
    }

    private BigDecimal sum(List<LineItemTax> items, java.util.function.Function<LineItemTax, BigDecimal> extractor) {
        return items.stream()
                .map(extractor)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(SCALE, ROUNDING);
    }

    public record LineItemTax(
            BigDecimal lineSubtotal,
            BigDecimal lineCgst,
            BigDecimal lineSgst,
            BigDecimal lineIgst,
            BigDecimal lineTotal
    ) {
    }

    public record InvoiceTax(
            Invoice.TaxType taxType,
            BigDecimal subtotal,
            BigDecimal totalCgst,
            BigDecimal totalSgst,
            BigDecimal totalIgst,
            BigDecimal grandTotal
    ) {
    }
}
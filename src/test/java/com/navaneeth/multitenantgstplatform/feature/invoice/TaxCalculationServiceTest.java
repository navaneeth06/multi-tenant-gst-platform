package com.navaneeth.multitenantgstplatform.feature.invoice;

import com.navaneeth.multitenantgstplatform.feature.invoice.entity.Invoice.TaxType;
import com.navaneeth.multitenantgstplatform.feature.invoice.service.TaxCalculationService;
import com.navaneeth.multitenantgstplatform.feature.invoice.service.TaxCalculationService.InvoiceTax;
import com.navaneeth.multitenantgstplatform.feature.invoice.service.TaxCalculationService.LineItemTax;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class TaxCalculationServiceTest {

    private final TaxCalculationService service = new TaxCalculationService();

    @Test
    void sameStateUsesCgstAndSgst() {
        LineItemTax tax = line("3", "99.99", "18", TaxType.INTRA_STATE);

        assertThat(tax.lineSubtotal()).isEqualByComparingTo("299.97");
        assertThat(tax.lineCgst()).isEqualByComparingTo("27.00");
        assertThat(tax.lineSgst()).isEqualByComparingTo("27.00");
        assertThat(tax.lineIgst()).isEqualByComparingTo("0");
        assertThat(tax.lineTotal()).isEqualByComparingTo("353.97");
    }

    @Test
    void differentStateUsesIgst() {
        LineItemTax tax = line("3", "99.99", "18", TaxType.INTER_STATE);

        assertThat(tax.lineCgst()).isEqualByComparingTo("0");
        assertThat(tax.lineSgst()).isEqualByComparingTo("0");
        assertThat(tax.lineIgst()).isEqualByComparingTo("53.99");
        assertThat(tax.lineTotal()).isEqualByComparingTo("353.96");
    }

    @Test
    void halfPaisaRoundsUp() {
        assertThat(line("1", "100.50", "5", TaxType.INTER_STATE).lineIgst()).isEqualByComparingTo("5.03");
    }

    @Test
    void totalsAreTheSumOfRoundedLines() {
        LineItemTax line = line("1", "100.50", "5", TaxType.INTER_STATE);

        InvoiceTax total = service.calculateInvoiceTotals(List.of(line, line, line), TaxType.INTER_STATE);

        assertThat(total.subtotal()).isEqualByComparingTo("301.50");
        assertThat(total.totalIgst()).isEqualByComparingTo("15.09");
        assertThat(total.grandTotal()).isEqualByComparingTo("316.59");
    }

    @Test
    void taxTypeDependsOnCustomerAndBranchState() {
        UUID karnataka = UUID.randomUUID();

        assertThat(service.determineTaxType(karnataka, karnataka)).isEqualTo(TaxType.INTRA_STATE);
        assertThat(service.determineTaxType(karnataka, UUID.randomUUID())).isEqualTo(TaxType.INTER_STATE);
    }

    private LineItemTax line(String quantity, String price, String rate, TaxType type) {
        return service.calculateLineItem(new BigDecimal(quantity), new BigDecimal(price), new BigDecimal(rate), type);
    }
}

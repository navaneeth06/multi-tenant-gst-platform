package com.navaneeth.multitenantgstplatform.feature.invoice;

import com.navaneeth.multitenantgstplatform.ApiClient.Response;
import com.navaneeth.multitenantgstplatform.IntegrationTest;
import com.navaneeth.multitenantgstplatform.TestData.Business;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

class InvoiceNumberingTest extends IntegrationTest {

    @Test
    void parallelInvoicesAcrossBranchesGetGapFreeNumbers() throws Exception {
        Business business = testData.createBusiness();
        AtomicInteger counter = new AtomicInteger();

        List<Integer> numbers = runInParallel(50, () -> {
            boolean useFirstBranch = counter.getAndIncrement() % 2 == 0;
            String branchId = useFirstBranch ? business.branchId() : business.secondBranchId();
            return numberOf(testData.createInvoice(business, branchId, business.token()));
        });

        List<Integer> oneToFifty = IntStream.rangeClosed(1, 50).boxed().toList();
        assertThat(numbers).containsExactlyInAnyOrderElementsOf(oneToFifty);
    }

    @Test
    void parallelDuplicatesCreateOneInvoice() throws Exception {
        Business business = testData.createBusiness();

        List<String> ids = runInParallel(20, () ->
                testData.createInvoice(business, business.branchId(), business.token(), "order-1").text("id"));

        assertThat(ids).hasSize(20).containsOnly(ids.getFirst());

        Response next = testData.createInvoice(business, business.branchId(), business.token());
        assertThat(numberOf(next)).isEqualTo(2);
    }

    @Test
    void eachGstinHasItsOwnSeries() {
        Business business = testData.createBusiness();
        testData.createInvoice(business, business.branchId(), business.token());

        String tamilNadu = testData.createGstRegistration("33", business.token());
        String branchId = testData.createBranch(tamilNadu, business.token());
        Response invoice = testData.createInvoice(business, branchId, business.token());

        assertThat(numberOf(invoice)).isEqualTo(1);
        assertThat(invoice.text("taxType")).isEqualTo("INTER_STATE");
    }

    @Test
    void priceChangeDoesNotAffectOldInvoices() {
        Business business = testData.createBusiness();
        String invoiceId = testData.createInvoice(business, business.branchId(), business.token()).text("id");

        Response update = api.patch("/products/" + business.productId(), Map.of("price", "500.00"), business.token());
        assertThat(update.status()).isEqualTo(200);

        Response invoice = api.get("/invoices/" + invoiceId, business.token());
        assertThat(invoice.text("grandTotal")).isEqualTo("353.97");
    }

    @Test
    void previewPricesTheInvoiceWithoutSavingIt() {
        Business business = testData.createBusiness();
        Map<String, Object> item = Map.of("productId", business.productId(), "quantity", 3);
        Map<String, Object> request =
                Map.of("branchId", business.branchId(), "customerId", business.customerId(), "items", List.of(item));

        Response preview = api.post("/invoices/preview", request, business.token());
        Response invoice = testData.createInvoice(business, business.branchId(), business.token());

        assertThat(preview.status()).isEqualTo(200);
        assertThat(preview.data().get("invoiceNumber").isNull()).isTrue();
        assertThat(preview.text("grandTotal")).isEqualTo(invoice.text("grandTotal"));
        assertThat(numberOf(invoice)).isEqualTo(1);
    }

    private int numberOf(Response invoice) {
        assertThat(invoice.status()).isEqualTo(201);
        String number = invoice.text("invoiceNumber");
        return Integer.parseInt(number.substring(number.lastIndexOf('-') + 1));
    }
}

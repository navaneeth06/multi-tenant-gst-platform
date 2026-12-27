package com.navaneeth.multitenantgstplatform.feature.invoice;

import com.navaneeth.multitenantgstplatform.ApiClient.Response;
import com.navaneeth.multitenantgstplatform.IntegrationTest;
import com.navaneeth.multitenantgstplatform.TestData.Business;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class InactiveRecordsTest extends IntegrationTest {

    @Test
    void inactiveBranchCannotBeInvoiced() {
        Business business = testData.createBusiness();
        assertThat(api.delete("/branches/" + business.branchId(), business.token()).status()).isEqualTo(200);

        Response invoice = testData.createInvoice(business, business.branchId(), business.token());

        assertThat(invoice.status()).isEqualTo(400);
    }

    @Test
    void inactiveProductCannotBeInvoiced() {
        Business business = testData.createBusiness();
        api.patch("/products/" + business.productId(), Map.of("active", false), business.token());

        Response invoice = testData.createInvoice(business, business.branchId(), business.token());

        assertThat(invoice.status()).isEqualTo(400);
    }

    @Test
    void retryOfAnEarlierInvoiceStillWorksAfterTheProductIsDeactivated() {
        Business business = testData.createBusiness();
        String id = testData.createInvoice(business, business.branchId(), business.token(), "order-1").text("id");
        api.patch("/products/" + business.productId(), Map.of("active", false), business.token());

        Response retry = testData.createInvoice(business, business.branchId(), business.token(), "order-1");

        assertThat(retry.text("id")).isEqualTo(id);
    }
}

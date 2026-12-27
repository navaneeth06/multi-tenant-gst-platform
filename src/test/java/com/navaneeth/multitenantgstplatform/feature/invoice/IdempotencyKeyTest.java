package com.navaneeth.multitenantgstplatform.feature.invoice;

import com.navaneeth.multitenantgstplatform.ApiClient.Response;
import com.navaneeth.multitenantgstplatform.IntegrationTest;
import com.navaneeth.multitenantgstplatform.TestData.Business;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class IdempotencyKeyTest extends IntegrationTest {

    @Test
    void retryWithTheSameDetailsReturnsTheSameInvoice() {
        Business business = testData.createBusiness();
        String id = create(business, "3", "order-1").text("id");

        Response retry = create(business, "3.0", "order-1");

        assertThat(retry.text("id")).isEqualTo(id);
    }

    @Test
    void sameKeyWithDifferentDetailsIsRejected() {
        Business business = testData.createBusiness();
        create(business, "3", "order-1");

        Response reused = create(business, "5", "order-1");
        Response next = create(business, "5", "order-2");

        assertThat(reused.status()).isEqualTo(409);
        assertThat(next.text("invoiceNumber")).endsWith("-0002");
    }

    private Response create(Business business, String quantity, String key) {
        return testData.createInvoice(business, business.branchId(), business.token(), key, quantity);
    }
}

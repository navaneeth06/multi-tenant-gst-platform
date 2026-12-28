package com.navaneeth.multitenantgstplatform.feature.customer;

import com.navaneeth.multitenantgstplatform.ApiClient.Response;
import com.navaneeth.multitenantgstplatform.IntegrationTest;
import com.navaneeth.multitenantgstplatform.TestData.Business;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class CustomerUpdateTest extends IntegrationTest {

    @Test
    void emptyFieldClearsItAndMissingFieldKeepsIt() {
        Business business = testData.createBusiness();
        String path = "/customers/" + business.customerId();
        api.patch(path, Map.of("phone", "9800000000", "gstin", "29ABCDE1234F1Z5"), business.token());

        Response update = api.patch(path, Map.of("name", "Renamed", "phone", ""), business.token());

        assertThat(update.status()).isEqualTo(200);
        assertThat(update.data().get("phone").isNull()).isTrue();
        assertThat(update.text("gstin")).isEqualTo("29ABCDE1234F1Z5");
        assertThat(update.text("name")).isEqualTo("Renamed");
    }
}

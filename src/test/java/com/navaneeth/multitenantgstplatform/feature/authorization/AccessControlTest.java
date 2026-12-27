package com.navaneeth.multitenantgstplatform.feature.authorization;

import com.fasterxml.jackson.databind.JsonNode;
import com.navaneeth.multitenantgstplatform.ApiClient.Response;
import com.navaneeth.multitenantgstplatform.IntegrationTest;
import com.navaneeth.multitenantgstplatform.TestData.Business;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class AccessControlTest extends IntegrationTest {

    @Test
    void requestWithoutTokenIsRejected() {
        assertThat(api.get("/invoices", null).status()).isEqualTo(401);
    }

    @Test
    void userNeedsThePermission() {
        Business business = testData.createBusiness();
        String viewer = testData.createStaff(business, business.branchId(), "Invoice:view");

        assertThat(api.get("/invoices", viewer).status()).isEqualTo(200);
        assertThat(api.get("/customers", viewer).status()).isEqualTo(403);
        assertThat(testData.createInvoice(business, business.branchId(), viewer).status()).isEqualTo(403);
    }

    @Test
    void userCannotUseAnotherBranch() {
        Business business = testData.createBusiness();
        String otherBranch = business.secondBranchId();
        String otherInvoice = testData.createInvoice(business, otherBranch, business.token(), "order-1").text("id");
        String staff = testData.createStaff(business, business.branchId(), "Invoice:view", "Invoice:add");

        assertThat(testData.createInvoice(business, otherBranch, staff).status()).isEqualTo(403);
        assertThat(api.get("/invoices/" + otherInvoice, staff).status()).isEqualTo(403);
        assertThat(api.get("/invoices?branchId=" + otherBranch, staff).status()).isEqualTo(403);
        assertThat(testData.createInvoice(business, business.branchId(), staff, "order-1").status()).isEqualTo(403);
    }

    @Test
    void invoiceListOnlyShowsTheUsersBranches() {
        Business business = testData.createBusiness();
        testData.createInvoice(business, business.branchId(), business.token());
        testData.createInvoice(business, business.secondBranchId(), business.token());
        String staff = testData.createStaff(business, business.branchId(), "Invoice:view");

        JsonNode invoices = api.get("/invoices", staff).data().get("content");

        assertThat(invoices).hasSize(1);
        assertThat(invoices.get(0).get("branchId").asText()).isEqualTo(business.branchId());
    }

    @Test
    void branchListOnlyShowsTheUsersBranches() {
        Business business = testData.createBusiness();
        String staff = testData.createStaff(business, business.branchId(), "Invoice:view");

        Response branches = api.get("/invoices/branches", staff);

        assertThat(branches.data()).hasSize(1);
        assertThat(branches.data().get(0).get("id").asText()).isEqualTo(business.branchId());
    }

    @Test
    void onlyPlatformAdminManagesTenantsAndSharedData() {
        Business business = testData.createBusiness();

        assertThat(api.get("/tenants", business.token()).status()).isEqualTo(403);
        assertThat(api.post("/units", Map.of("name", "Box"), business.token()).status()).isEqualTo(403);
    }

    @Test
    void businessesCannotReachEachOther() {
        Business owner = testData.createBusiness();
        String invoiceId = testData.createInvoice(owner, owner.branchId(), owner.token()).text("id");
        String other = testData.createBusiness().token();

        assertThat(api.get("/invoices/" + invoiceId, other).status()).isEqualTo(404);
        assertThat(api.get("/customers/" + owner.customerId(), other).status()).isEqualTo(404);
        assertThat(api.get("/products/" + owner.productId(), other).status()).isEqualTo(404);
        assertThat(api.get("/branches/" + owner.branchId(), other).status()).isEqualTo(404);
        assertThat(api.get("/roles/" + testData.adminRoleId(owner) + "/permissions", other).status()).isEqualTo(404);
        assertThat(testData.createInvoice(owner, owner.branchId(), other).status()).isEqualTo(404);
        assertThat(api.get("/invoices", other).data().get("content")).isEmpty();
    }
}

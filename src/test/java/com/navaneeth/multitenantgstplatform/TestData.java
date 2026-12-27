package com.navaneeth.multitenantgstplatform;

import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.test.context.TestComponent;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@TestComponent
@RequiredArgsConstructor
public class TestData {

    public static final String SUPER_ADMIN = "superadmin@test.in";
    public static final String PASSWORD = "Password1";

    private final ApiClient api;

    public record Business(
            String tenantId,
            String email,
            String token,
            String branchId,
            String secondBranchId,
            String customerId,
            String productId
    ) {
    }

    public Business createBusiness() {

        String name = unique();
        String email = name + "@test.in";
        Map<String, String> admin = Map.of("name", name, "email", email, "password", PASSWORD);

        String tenantId = create("/tenants",
                Map.of("name", name, "slug", name, "email", email, "admin", admin), superAdminToken());
        String token = login(email);

        String registrationId = createGstRegistration("29", token);
        String customerId = createCustomer("Customer", token);

        return new Business(
                tenantId,
                email,
                token,
                createBranch(registrationId, token),
                createBranch(registrationId, token),
                customerId,
                createProduct("Product", "SKU-1", token)
        );
    }

    public String createGstRegistration(String stateCode, String token) {
        return create("/gst-registrations",
                Map.of("stateId", stateId(stateCode, token), "gstin", stateCode + "ABCDE1234F1Z5"), token);
    }

    public String createCustomer(String name, String token) {
        return create("/customers", Map.of("name", name, "stateId", stateId("29", token)), token);
    }

    public String createBranch(String registrationId, String token) {
        return create("/branches", Map.of("name", unique(), "gstRegistrationId", registrationId), token);
    }

    public ApiClient.Response createInvoice(Business business, String branchId, String token) {
        return createInvoice(business, branchId, token, null);
    }

    public ApiClient.Response createInvoice(Business business, String branchId, String token, String idempotencyKey) {
        return createInvoice(business, branchId, token, idempotencyKey, "3");
    }

    public ApiClient.Response createInvoice(Business business, String branchId, String token, String idempotencyKey,
                                            String quantity) {
        Map<String, Object> item = Map.of("productId", business.productId(), "quantity", quantity);
        return api.post("/invoices",
                Map.of("branchId", branchId, "customerId", business.customerId(), "items", List.of(item)),
                token, idempotencyKey);
    }

    public String createStaff(Business business, String branchId, String... permissions) {

        String roleId = create("/roles", Map.of("name", "Staff", "slug", unique()), business.token());
        api.put("/roles/" + roleId + "/permissions",
                Map.of("permissionIds", permissionIds(business, List.of(permissions))), business.token());

        String email = unique() + "@test.in";
        create("/users", Map.of(
                "name", "Staff", "email", email, "password", PASSWORD,
                "roleIds", List.of(roleId), "branchIds", List.of(branchId)), business.token());

        return login(email);
    }

    public String adminRoleId(Business business) {
        return findId("/roles", "slug", "admin", business.token());
    }

    public String superAdminToken() {
        return login(SUPER_ADMIN);
    }

    public String unique() {
        return UUID.randomUUID().toString().substring(0, 13);
    }

    private String login(String email) {
        return api.post("/auth/login", Map.of("email", email, "password", PASSWORD), null).text("accessToken");
    }

    public String createProduct(String name, String sku, String token) {

        String superAdmin = superAdminToken();
        String rateId = findId("/gst-rates", "ratePercent", "18.0", superAdmin);
        if (rateId == null) {
            rateId = create("/gst-rates", Map.of("ratePercent", 18), superAdmin);
        }

        return create("/products", Map.of(
                "name", name,
                "sku", sku,
                "price", "99.99",
                "gstRateId", rateId,
                "hsnCodeId", create("/hsn-codes", Map.of("code", unique(), "gstRateId", rateId), superAdmin),
                "unitId", create("/units", Map.of("name", unique()), superAdmin)), token);
    }

    private List<String> permissionIds(Business business, List<String> names) {

        JsonNode all = api.get("/roles/" + adminRoleId(business) + "/permissions", business.token())
                .data().get("permissions");

        List<String> ids = new ArrayList<>();
        for (JsonNode permission : all) {
            if (names.contains(permission.get("moduleName").asText() + ":" + permission.get("action").asText())) {
                ids.add(permission.get("id").asText());
            }
        }
        return ids;
    }

    private String stateId(String gstCode, String token) {
        return findId("/states", "gstCode", gstCode, token);
    }

    private String create(String path, Object body, String token) {
        ApiClient.Response response = api.post(path, body, token);
        assertThat(response.status()).as("POST " + path).isBetween(200, 299);
        return response.text("id");
    }

    private String findId(String path, String field, String value, String token) {
        for (JsonNode item : api.get(path, token).data()) {
            if (item.get(field).asText().equals(value)) {
                return item.get("id").asText();
            }
        }
        return null;
    }
}

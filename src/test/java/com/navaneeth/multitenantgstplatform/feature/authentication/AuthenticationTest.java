package com.navaneeth.multitenantgstplatform.feature.authentication;

import com.navaneeth.multitenantgstplatform.ApiClient.Response;
import com.navaneeth.multitenantgstplatform.IntegrationTest;
import com.navaneeth.multitenantgstplatform.TestData;
import com.navaneeth.multitenantgstplatform.TestData.Business;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class AuthenticationTest extends IntegrationTest {

    @Test
    void loginIgnoresEmailCase() {
        Business business = testData.createBusiness();

        assertThat(login(business.email().toUpperCase(), TestData.PASSWORD).status()).isEqualTo(200);
        assertThat(login(business.email(), "wrong-password").status()).isEqualTo(401);
    }

    @Test
    void loginReturnsTheBusinessAndPermissions() {
        Business business = testData.createBusiness();

        Response response = login(business.email(), TestData.PASSWORD);

        assertThat(response.data().at("/user/tenantId").asText()).isEqualTo(business.tenantId());
        assertThat(permissions(response)).contains("invoice:add", "customer:view");
        assertThat(permissions(login(TestData.SUPER_ADMIN, TestData.PASSWORD))).isEmpty();
    }

    @Test
    void refreshTokenWorksOnce() {
        String oldToken = loginAndGetRefreshToken(testData.createBusiness());

        Response renewed = refresh(oldToken);

        assertThat(api.get("/customers", renewed.text("accessToken")).status()).isEqualTo(200);
        assertThat(refresh(oldToken).status()).isEqualTo(401);
        assertThat(refresh(renewed.text("refreshToken")).status()).isEqualTo(200);
    }

    @Test
    void parallelRefreshSucceedsOnlyOnce() throws Exception {
        String token = loginAndGetRefreshToken(testData.createBusiness());

        List<Integer> statuses = runInParallel(20, () -> refresh(token).status());

        assertThat(Collections.frequency(statuses, 200)).isEqualTo(1);
        assertThat(Collections.frequency(statuses, 401)).isEqualTo(19);
    }

    @Test
    void logoutCancelsTheRefreshToken() {
        String token = loginAndGetRefreshToken(testData.createBusiness());

        api.post("/auth/logout", Map.of("refreshToken", token), null);

        assertThat(refresh(token).status()).isEqualTo(401);
    }

    @Test
    void deactivatedBusinessIsLockedOutImmediately() {
        Business business = testData.createBusiness();
        String refreshToken = loginAndGetRefreshToken(business);

        api.patch("/tenants/" + business.tenantId() + "/status", null, testData.superAdminToken());

        assertThat(api.get("/customers", business.token()).status()).isEqualTo(401);
        assertThat(refresh(refreshToken).status()).isEqualTo(401);
        assertThat(login(business.email(), TestData.PASSWORD).status()).isEqualTo(403);
    }

    private Response login(String email, String password) {
        return api.post("/auth/login", Map.of("email", email, "password", password), null);
    }

    private String loginAndGetRefreshToken(Business business) {
        return login(business.email(), TestData.PASSWORD).text("refreshToken");
    }

    private List<String> permissions(Response response) {
        List<String> permissions = new ArrayList<>();
        response.data().get("permissions").forEach(permission -> permissions.add(permission.asText()));
        return permissions;
    }

    private Response refresh(String token) {
        return api.post("/auth/refresh", Map.of("refreshToken", token), null);
    }
}

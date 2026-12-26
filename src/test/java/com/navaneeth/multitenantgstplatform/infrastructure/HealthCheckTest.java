package com.navaneeth.multitenantgstplatform.infrastructure;

import com.navaneeth.multitenantgstplatform.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.ResponseEntity;

import static org.assertj.core.api.Assertions.assertThat;

class HealthCheckTest extends IntegrationTest {

    @Autowired
    private TestRestTemplate http;

    @Test
    void healthIsPublicAndUp() {
        ResponseEntity<String> response = http.getForEntity("/actuator/health", String.class);

        assertThat(response.getStatusCode().value()).isEqualTo(200);
        assertThat(response.getBody()).isEqualTo("{\"status\":\"UP\"}");
    }

    @Test
    void otherActuatorEndpointsAreNotPublic() {
        assertThat(http.getForEntity("/actuator/env", String.class).getStatusCode().value()).isEqualTo(401);
    }
}

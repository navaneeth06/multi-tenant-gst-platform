package com.navaneeth.multitenantgstplatform;

import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.test.context.TestComponent;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;

@TestComponent
@RequiredArgsConstructor
public class ApiClient {

    private final TestRestTemplate http;

    public record Response(int status, JsonNode data) {

        public String text(String field) {
            return data.get(field).asText();
        }
    }

    public Response get(String path, String token) {
        return send(HttpMethod.GET, path, null, token, null);
    }

    public Response post(String path, Object body, String token) {
        return send(HttpMethod.POST, path, body, token, null);
    }

    public Response post(String path, Object body, String token, String idempotencyKey) {
        return send(HttpMethod.POST, path, body, token, idempotencyKey);
    }

    public Response put(String path, Object body, String token) {
        return send(HttpMethod.PUT, path, body, token, null);
    }

    public Response patch(String path, Object body, String token) {
        return send(HttpMethod.PATCH, path, body, token, null);
    }

    public Response delete(String path, String token) {
        return send(HttpMethod.DELETE, path, null, token, null);
    }

    private Response send(HttpMethod method, String path, Object body, String token, String idempotencyKey) {

        HttpHeaders headers = new HttpHeaders();
        if (token != null) {
            headers.setBearerAuth(token);
        }
        if (idempotencyKey != null) {
            headers.set("Idempotency-Key", idempotencyKey);
        }

        ResponseEntity<JsonNode> response = http.exchange(
                "/api/v1" + path, method, new HttpEntity<>(body, headers), JsonNode.class);

        return new Response(response.getStatusCode().value(), response.getBody().get("data"));
    }
}

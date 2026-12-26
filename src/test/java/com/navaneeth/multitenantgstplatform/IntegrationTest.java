package com.navaneeth.multitenantgstplatform;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Import;
import org.testcontainers.containers.PostgreSQLContainer;

import java.util.Collections;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        args = "--seed=states",
        properties = {
                "jwt.secret=test-secret-that-is-at-least-32-characters",
                "app.superadmin.email=" + TestData.SUPER_ADMIN,
                "app.superadmin.password=" + TestData.PASSWORD,
                "spring.jpa.show-sql=false",
                "app.outbox.enabled=false",
                "app.einvoice.mock-failure-rate=0"
        }
)
@Import({ApiClient.class, TestData.class})
public abstract class IntegrationTest {

    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

    static {
        POSTGRES.start();
    }

    @Autowired
    protected ApiClient api;

    @Autowired
    protected TestData testData;

    protected <T> List<T> runInParallel(int times, Callable<T> task) throws Exception {
        try (ExecutorService executor = Executors.newFixedThreadPool(times)) {
            List<Future<T>> results = executor.invokeAll(Collections.nCopies(times, task));
            return results.stream().map(Future::resultNow).toList();
        }
    }
}

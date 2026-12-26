package com.navaneeth.multitenantgstplatform.feature.einvoice;

import com.navaneeth.multitenantgstplatform.ApiClient.Response;
import com.navaneeth.multitenantgstplatform.IntegrationTest;
import com.navaneeth.multitenantgstplatform.TestData.Business;
import com.navaneeth.multitenantgstplatform.feature.einvoice.client.EInvoiceClient;
import com.navaneeth.multitenantgstplatform.feature.einvoice.entity.OutboxEvent;
import com.navaneeth.multitenantgstplatform.feature.einvoice.repository.OutboxEventRepository;
import com.navaneeth.multitenantgstplatform.feature.einvoice.service.OutboxWorker;
import com.navaneeth.multitenantgstplatform.feature.invoice.entity.Invoice;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.*;

class EInvoiceOutboxTest extends IntegrationTest {

    @Autowired
    private OutboxWorker worker;

    @Autowired
    private OutboxEventRepository outboxEvents;

    @MockitoSpyBean
    private EInvoiceClient eInvoiceClient;

    @Test
    void newInvoiceIsRegisteredByTheWorker() {
        Business business = testData.createBusiness();
        Response created = testData.createInvoice(business, business.branchId(), business.token());
        assertThat(created.text("status")).isEqualTo("PENDING_IRN");

        runWorker();

        Response invoice = getInvoice(business, created.text("id"));
        assertThat(invoice.text("status")).isEqualTo("IRN_GENERATED");
        assertThat(invoice.text("irn")).hasSize(64);
    }

    @Test
    void failedRegistrationIsRetriedLater() {
        Business business = testData.createBusiness();
        UUID invoiceId = createInvoice(business);
        doThrow(new IllegalStateException("Portal is down")).when(eInvoiceClient).register(invoiceWithId(invoiceId));

        runWorker();

        OutboxEvent event = eventFor(invoiceId);
        assertThat(event.getStatus()).isEqualTo(OutboxEvent.Status.PENDING);
        assertThat(event.getAttempts()).isEqualTo(1);
        assertThat(event.getNextAttemptAt()).isAfter(OffsetDateTime.now());

        reset(eInvoiceClient);
        makeRetryDue(invoiceId);
        runWorker();

        assertThat(eventFor(invoiceId).getStatus()).isEqualTo(OutboxEvent.Status.PROCESSED);
        assertThat(getInvoice(business, invoiceId.toString()).text("status")).isEqualTo("IRN_GENERATED");
    }

    @Test
    void givesUpAfterTooManyFailures() {
        Business business = testData.createBusiness();
        UUID invoiceId = createInvoice(business);
        doThrow(new IllegalStateException("Portal is down")).when(eInvoiceClient).register(invoiceWithId(invoiceId));

        for (int attempt = 1; attempt <= OutboxWorker.MAX_ATTEMPTS; attempt++) {
            makeRetryDue(invoiceId);
            runWorker();
        }

        assertThat(eventFor(invoiceId).getStatus()).isEqualTo(OutboxEvent.Status.FAILED);
        assertThat(getInvoice(business, invoiceId.toString()).text("status")).isEqualTo("IRN_FAILED");
    }

    @Test
    void parallelWorkersRegisterEachInvoiceOnce() throws Exception {
        Business business = testData.createBusiness();
        List<UUID> invoiceIds = IntStream.range(0, 30).mapToObj(i -> createInvoice(business)).toList();
        doAnswer(call -> {
            Thread.sleep(20);
            return call.callRealMethod();
        }).when(eInvoiceClient).register(any());

        runInParallel(5, () -> {
            runWorker();
            return null;
        });

        for (UUID invoiceId : invoiceIds) {
            verify(eInvoiceClient, times(1)).register(invoiceWithId(invoiceId));
        }
    }

    private void runWorker() {
        while (worker.processBatch() > 0) {
            // keep going until nothing is due
        }
    }

    private UUID createInvoice(Business business) {
        return UUID.fromString(testData.createInvoice(business, business.branchId(), business.token()).text("id"));
    }

    private Response getInvoice(Business business, String id) {
        return api.get("/invoices/" + id, business.token());
    }

    private OutboxEvent eventFor(UUID invoiceId) {
        return outboxEvents.findByAggregateId(invoiceId).orElseThrow();
    }

    private void makeRetryDue(UUID invoiceId) {
        OutboxEvent event = eventFor(invoiceId);
        event.setNextAttemptAt(OffsetDateTime.now().minusMinutes(1));
        outboxEvents.save(event);
    }

    private static Invoice invoiceWithId(UUID id) {
        return argThat(invoice -> invoice != null && invoice.getId().equals(id));
    }
}

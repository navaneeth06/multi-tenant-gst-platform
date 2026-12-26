package com.navaneeth.multitenantgstplatform.feature.einvoice.service;

import com.navaneeth.multitenantgstplatform.feature.einvoice.client.EInvoiceClient;
import com.navaneeth.multitenantgstplatform.feature.einvoice.entity.OutboxEvent;
import com.navaneeth.multitenantgstplatform.feature.einvoice.repository.OutboxEventRepository;
import com.navaneeth.multitenantgstplatform.feature.invoice.entity.Invoice;
import com.navaneeth.multitenantgstplatform.feature.invoice.repository.InvoiceRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.List;

/**
 * Registers new invoices with the e-invoice portal. Invoices are saved together with an outbox event,
 * so none is lost if the portal is down or the app stops before registering them.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OutboxWorker {

    public static final int MAX_ATTEMPTS = 5;
    private static final int BATCH_SIZE = 20;
    private static final Duration FIRST_RETRY_DELAY = Duration.ofSeconds(10);

    private final OutboxEventRepository outboxEventRepository;
    private final InvoiceRepository invoiceRepository;
    private final EInvoiceClient eInvoiceClient;

    @Scheduled(fixedDelayString = "${app.outbox.poll-interval-ms}")
    @Transactional
    public int processBatch() {
        List<OutboxEvent> events = outboxEventRepository.lockNextBatch(BATCH_SIZE);
        events.forEach(this::process);
        return events.size();
    }

    private void process(OutboxEvent event) {
        try {
            Invoice invoice = invoiceRepository.findById(event.getAggregateId())
                    .orElseThrow(() -> new IllegalStateException("Invoice not found"));

            if (invoice.getIrn() == null) {
                invoice.setIrn(eInvoiceClient.register(invoice));
                invoice.setIrnGeneratedAt(OffsetDateTime.now());
            }
            invoice.setStatus(Invoice.InvoiceStatus.IRN_GENERATED);

            event.setStatus(OutboxEvent.Status.PROCESSED);
            event.setProcessedAt(OffsetDateTime.now());
        } catch (RuntimeException e) {
            recordFailure(event, e.getMessage());
        }
    }

    private void recordFailure(OutboxEvent event, String error) {
        int attempts = event.getAttempts() + 1;
        event.setAttempts(attempts);
        event.setLastError(error == null ? null : error.substring(0, Math.min(error.length(), 500)));

        if (attempts >= MAX_ATTEMPTS) {
            event.setStatus(OutboxEvent.Status.FAILED);
            invoiceRepository.findById(event.getAggregateId())
                    .ifPresent(invoice -> invoice.setStatus(Invoice.InvoiceStatus.IRN_FAILED));
            log.error("E-invoice registration failed for invoice {} after {} attempts: {}",
                    event.getAggregateId(), attempts, error);
            return;
        }

        // Wait 10s, 20s, 40s, ... so a struggling portal isn't flooded with retries.
        event.setNextAttemptAt(OffsetDateTime.now().plus(FIRST_RETRY_DELAY.multipliedBy(1L << (attempts - 1))));
        log.warn("E-invoice registration failed for invoice {} (attempt {}): {}",
                event.getAggregateId(), attempts, error);
    }
}

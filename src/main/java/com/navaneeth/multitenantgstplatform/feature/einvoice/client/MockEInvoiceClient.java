package com.navaneeth.multitenantgstplatform.feature.einvoice.client;

import com.navaneeth.multitenantgstplatform.feature.invoice.entity.Invoice;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Stands in for the government e-invoice portal and fails some calls at random, so retries can be seen.
 */
@Component
public class MockEInvoiceClient implements EInvoiceClient {

    private final double failureRate;

    public MockEInvoiceClient(@Value("${app.einvoice.mock-failure-rate}") double failureRate) {
        this.failureRate = failureRate;
    }

    @Override
    public String register(Invoice invoice) {
        if (ThreadLocalRandom.current().nextDouble() < failureRate) {
            throw new IllegalStateException("E-invoice portal is unavailable");
        }

        // The real IRN is a SHA-256 hash of the GSTIN, financial year, document type and number,
        // so registering the same invoice twice gives the same IRN.
        String source = invoice.getGstRegistration().getGstin() + invoice.getFinancialYear()
                + "INV" + invoice.getInvoiceNumber();
        return sha256(source);
    }

    private String sha256(String value) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}

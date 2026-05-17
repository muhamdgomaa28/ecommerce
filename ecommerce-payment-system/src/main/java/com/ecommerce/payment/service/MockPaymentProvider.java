package com.ecommerce.payment.service;

import com.ecommerce.payment.api.dto.PaymentWebhookRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.beans.factory.annotation.Value;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Mock Payment Provider Service
 * Simulates external payment provider behavior for testing
 *
 * Features:
 * - Generates payment intents
 * - Simulates payment processing with delay
 * - Sends webhook callbacks to our service
 * - Can simulate failures
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MockPaymentProvider {
    //private final RestTemplate restTemplate; todo needs to be added to config

    @Value("${payment.webhook.url:http://localhost:8080/api/v1/payments/webhook}")
    private String webhookUrl;

    // TODO: Replace with persistent cache (Redis/DB) for production
    private final Map<String, PaymentSimulation> paymentStore = new ConcurrentHashMap<>();

    /**
     * Represents a simulated payment
     */
    public static class PaymentSimulation {
        public String paymentIntentId;
        public String status; // PENDING, CONFIRMED, FAILED
        public long createdTime;
        public boolean shouldFail = false;

        public PaymentSimulation(String paymentIntentId) {
            this.paymentIntentId = paymentIntentId;
            this.status = "PENDING";
            this.createdTime = System.currentTimeMillis();
        }
    }

    /**
     * Start payment - creates payment intent and simulates processing
     * In real scenario, this would call actual payment provider API
     */
    public String startPayment(String orderId, String paymentMethodId) {
        String paymentIntentId = "pi_" + UUID.randomUUID().toString().substring(0, 24);

        PaymentSimulation simulation = new PaymentSimulation(paymentIntentId);
        paymentStore.put(paymentIntentId, simulation);

        log.info("Mock payment started: paymentIntentId={}, orderId={}", paymentIntentId, orderId);

        // In real scenario, would send to provider
        // Simulate processing delay
        scheduleWebhookCallback(paymentIntentId);

        return paymentIntentId;
    }

    public void confirmPayment(String paymentIntentId) {
        PaymentSimulation simulation = paymentStore.get(paymentIntentId);
        if (simulation == null) {
            throw new IllegalArgumentException("Payment not found: " + paymentIntentId);
        }

        simulation.status = "CONFIRMED";
        log.info("Mock payment confirmed: paymentIntentId={}", paymentIntentId);
        sendWebhook(paymentIntentId, "CONFIRMED");
    }

    /**
     * Fail payment - simulates payment failure
     */
    public void failPayment(String paymentIntentId) {
        PaymentSimulation simulation = paymentStore.get(paymentIntentId);
        if (simulation == null) {
            throw new IllegalArgumentException("Payment not found: " + paymentIntentId);
        }

        simulation.status = "FAILED";
        log.info("Mock payment failed: paymentIntentId={}", paymentIntentId);

        // Send webhook immediately
        sendWebhook(paymentIntentId, "FAILED");
    }

    /**
     * Schedule webhook callback (simulates async payment processing)
     * In real scenario, provider would call our webhook after processing
     */
    private void scheduleWebhookCallback(String paymentIntentId) {
        // Simulate 1 second processing delay
        new Thread(() -> {
            try {
                Thread.sleep(1000);

                PaymentSimulation simulation = paymentStore.get(paymentIntentId);
                if (simulation != null && simulation.shouldFail) {
                    simulation.status = "FAILED";
                    sendWebhook(paymentIntentId, "FAILED");
                } else {
                    simulation.status = "CONFIRMED";
                    sendWebhook(paymentIntentId, "CONFIRMED");
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }).start();
    }

    /**
     * Send webhook to our service
     * Simulates payment provider calling our webhook endpoint
     */
    private void sendWebhook(String paymentIntentId, String status) {
        try {
            PaymentWebhookRequest webhook = PaymentWebhookRequest.builder()
                    .paymentIntentId(paymentIntentId)
                    .status(status)
                    .idempotencyKey("idempotency_" + paymentIntentId + "_" + System.nanoTime())
                    .build();

            log.info("Sending webhook callback: paymentIntentId={}, status={}", paymentIntentId, status);

            // In real scenario, would use RestTemplate
            // For now, just log
            // restTemplate.postForObject(webhookUrl, webhook, String.class);

        } catch (Exception e) {
            log.error("Error sending webhook", e);
        }
    }

    /**
     * Get payment status
     */
    public String getPaymentStatus(String paymentIntentId) {
        PaymentSimulation simulation = paymentStore.get(paymentIntentId);
        if (simulation == null) {
            throw new IllegalArgumentException("Payment not found: " + paymentIntentId);
        }
        return simulation.status;
    }

    /**
     * Configure payment to fail (for testing failure scenarios)
     */
    public void setPaymentToFail(String paymentIntentId) {
        PaymentSimulation simulation = paymentStore.get(paymentIntentId);
        if (simulation != null) {
            simulation.shouldFail = true;
            log.info("Configured payment to fail: paymentIntentId={}", paymentIntentId);
        }
    }

    /**
     * Resend webhook (for testing idempotency)
     * Same webhook sent twice should produce same result
     */
    public void resendWebhook(String paymentIntentId) {
        PaymentSimulation simulation = paymentStore.get(paymentIntentId);
        if (simulation == null) {
            throw new IllegalArgumentException("Payment not found: " + paymentIntentId);
        }

        log.info("Resending webhook (testing idempotency): paymentIntentId={}", paymentIntentId);
        sendWebhook(paymentIntentId, simulation.status);
    }

    /**
     * Clear store (for testing/cleanup)
     */
    public void clear() {
        paymentStore.clear();
        log.info("Mock payment provider store cleared");
    }
}


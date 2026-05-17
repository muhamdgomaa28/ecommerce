package com.ecommerce.payment.api.controller;

import com.ecommerce.payment.api.dto.PaymentWebhookRequest;
import com.ecommerce.payment.domain.Order;
import com.ecommerce.payment.repository.OrderRepository;
import com.ecommerce.payment.service.OrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * Payment Webhook Controller
 * Handles incoming webhook notifications from payment provider
 *
 * Key features:
 * - Idempotent webhook processing
 * - Handles duplicate webhooks gracefully
 * - No double charges guaranteed
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/payments")
@RequiredArgsConstructor
public class PaymentController {
    private final OrderService orderService;

    private final OrderRepository orderRepository;
    /**
     * POST /payments/webhook - Handle payment provider webhook
     *
     * Idempotent endpoint that handles:
     * - Payment confirmed events
     * - Payment failed events
     * - Duplicate webhooks (same idempotencyKey)
     *
     * Business Rules:
     * - Same webhook (same idempotencyKey) is never processed twice
     * - No double charges possible
     * - Order state transitions are atomic
     */

    @PostMapping("/webhook")
    public ResponseEntity<String> handlePaymentWebhook(@RequestBody PaymentWebhookRequest webhook) {
        log.info("Webhook received: paymentIntentId={}, status={}, idempotencyKey={}",
                webhook.getPaymentIntentId(), webhook.getStatus(), webhook.getIdempotencyKey());
        orderRepository.findAll();
        // Validate webhook
        if (webhook.getPaymentIntentId() == null || webhook.getStatus() == null) {
            log.error("Invalid webhook: missing required fields");
            return ResponseEntity.badRequest().body("Invalid webhook format");
        }

        try {
            Order order;

            if ("CONFIRMED".equalsIgnoreCase(webhook.getStatus())) {
                // Handle payment confirmed
                order = orderService.handlePaymentConfirmed(
                        webhook.getPaymentIntentId(),
                        webhook.getIdempotencyKey());

                log.info("Payment confirmed for order: {}", order.getId());
                return ResponseEntity.ok("Payment confirmed");

            } else if ("FAILED".equalsIgnoreCase(webhook.getStatus())) {
                order = orderService.handlePaymentFailed(
                        webhook.getPaymentIntentId(),
                        webhook.getIdempotencyKey());

                log.info("Payment failed for order: {}", order.getId());
                return ResponseEntity.ok("Payment failed");

            } else {
                log.error("Unknown payment status: {}", webhook.getStatus());
                return ResponseEntity.badRequest().body("Unknown status");
            }

        } catch (IllegalArgumentException e) {
            log.error("Order not found for payment: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Order not found");
        } catch (IllegalStateException e) {
            log.error("Invalid order state transition: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.CONFLICT).body("Invalid order state");
        } catch (Exception e) {
            log.error("Error processing webhook", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Error processing webhook");
        }
    }
}


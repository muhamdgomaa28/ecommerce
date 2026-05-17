package com.ecommerce.payment.api.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Webhook payload from payment provider
 * Contains idempotency key for handling duplicate webhooks
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PaymentWebhookRequest {
    private String paymentIntentId;
    private String status;  // "CONFIRMED" or "FAILED"
    private String idempotencyKey;  // For handling duplicate webhooks
}


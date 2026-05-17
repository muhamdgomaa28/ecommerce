package com.ecommerce.payment.domain;

/**
 * Payment attempt status enumeration
 * Tracks the state of individual payment attempts
 */
public enum PaymentAttemptStatus {
    PENDING,    // Waiting for provider response
    CONFIRMED,  // Payment successfully confirmed
    FAILED      // Payment was rejected
}


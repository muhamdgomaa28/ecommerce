package com.ecommerce.payment.domain;

/**
 * Order state machine enumeration
 * Defines valid states and enforces allowed transitions
 */
public enum OrderStatus {
    CREATED,           // Initial state after checkout
    PENDING_PAYMENT,   // Waiting for payment confirmation
    PAYMENT_FAILED,    // Payment was rejected, can retry
    PAID,              // Payment confirmed, order complete
    CANCELLED;         // Order was cancelled (optional)

    /**
     * Validate if a transition from currentStatus to newStatus is allowed
     * @param currentStatus Current order status
     * @param newStatus Desired new status
     * @return true if transition is valid, false otherwise
     */
    public static boolean isValidTransition(OrderStatus currentStatus, OrderStatus newStatus) {
        if (currentStatus == null) {
            return false;
        }

        return switch (currentStatus) {
            case CREATED -> newStatus == PENDING_PAYMENT || newStatus == CANCELLED;
            case PENDING_PAYMENT -> newStatus == PAID || newStatus == PAYMENT_FAILED;
            case PAYMENT_FAILED -> newStatus == PENDING_PAYMENT || newStatus == CANCELLED;
            case PAID, CANCELLED -> false;
        };
    }
}


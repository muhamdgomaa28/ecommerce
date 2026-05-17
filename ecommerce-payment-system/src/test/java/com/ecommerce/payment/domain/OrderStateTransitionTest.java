package com.ecommerce.payment.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit Test: Order State Machine Transitions
 *
 * Validates that order state transitions follow business rules:
 * 1. Only valid transitions are allowed
 * 2. Terminal states cannot transition
 * 3. All paths are tested
 */
@DisplayName("Order State Transition Tests")
class OrderStateTransitionTest {

    @Test
    @DisplayName("CREATED → PENDING_PAYMENT transition is valid")
    void testValidTransitionCreatedToPendingPayment() {
        assertTrue(OrderStatus.isValidTransition(OrderStatus.CREATED, OrderStatus.PENDING_PAYMENT),
                "Should allow transition from CREATED to PENDING_PAYMENT");
    }

    @Test
    @DisplayName("CREATED → CANCELLED transition is valid")
    void testValidTransitionCreatedToCancelled() {
        assertTrue(OrderStatus.isValidTransition(OrderStatus.CREATED, OrderStatus.CANCELLED),
                "Should allow transition from CREATED to CANCELLED");
    }

    @Test
    void testInvalidTransitionCreatedToPaid() {
        assertFalse(OrderStatus.isValidTransition(OrderStatus.CREATED, OrderStatus.PAID));
    }

    @Test
    @DisplayName("PENDING_PAYMENT → PAID transition is valid")
    void testValidTransitionPendingPaymentToPaid() {
        assertTrue(OrderStatus.isValidTransition(OrderStatus.PENDING_PAYMENT, OrderStatus.PAID),
                "Should allow transition from PENDING_PAYMENT to PAID");
    }

    @Test
    @DisplayName("PENDING_PAYMENT → PAYMENT_FAILED transition is valid")
    void testValidTransitionPendingPaymentToFailed() {
        assertTrue(OrderStatus.isValidTransition(OrderStatus.PENDING_PAYMENT, OrderStatus.PAYMENT_FAILED),
                "Should allow transition from PENDING_PAYMENT to PAYMENT_FAILED");
    }

    @Test
    @DisplayName("PAYMENT_FAILED → PENDING_PAYMENT transition is valid (retry)")
    void testValidTransitionFailedToPendingPayment() {
        assertTrue(OrderStatus.isValidTransition(OrderStatus.PAYMENT_FAILED, OrderStatus.PENDING_PAYMENT),
                "Should allow transition from PAYMENT_FAILED to PENDING_PAYMENT for retry");
    }

    @Test
    @DisplayName("PAYMENT_FAILED → CANCELLED transition is valid")
    void testValidTransitionFailedToCancelled() {
        assertTrue(OrderStatus.isValidTransition(OrderStatus.PAYMENT_FAILED, OrderStatus.CANCELLED),
                "Should allow transition from PAYMENT_FAILED to CANCELLED");
    }

    @Test
    @DisplayName("PAID is terminal state - no transitions allowed")
    void testTerminalStatePaid() {
        assertFalse(OrderStatus.isValidTransition(OrderStatus.PAID, OrderStatus.CANCELLED),
                "Should NOT allow transition from PAID to CANCELLED");
        assertFalse(OrderStatus.isValidTransition(OrderStatus.PAID, OrderStatus.CREATED),
                "Should NOT allow transition from PAID to CREATED");
        assertFalse(OrderStatus.isValidTransition(OrderStatus.PAID, OrderStatus.PAYMENT_FAILED),
                "Should NOT allow transition from PAID to PAYMENT_FAILED");
    }

    @Test
    @DisplayName("CANCELLED is terminal state - no transitions allowed")
    void testTerminalStateCancelled() {
        assertFalse(OrderStatus.isValidTransition(OrderStatus.CANCELLED, OrderStatus.CREATED),
                "Should NOT allow transition from CANCELLED to CREATED");
        assertFalse(OrderStatus.isValidTransition(OrderStatus.CANCELLED, OrderStatus.PENDING_PAYMENT),
                "Should NOT allow transition from CANCELLED to PENDING_PAYMENT");
        assertFalse(OrderStatus.isValidTransition(OrderStatus.CANCELLED, OrderStatus.PAID),
                "Should NOT allow transition from CANCELLED to PAID");
    }

    @Test
    @DisplayName("Null current status is invalid")
    void testNullCurrentStatus() {
        assertFalse(OrderStatus.isValidTransition(null, OrderStatus.PENDING_PAYMENT),
                "Should NOT allow transition from null status");
    }

    @Test
    void testOrderEntityThrowsExceptionOnInvalidTransition() {
        Order order = Order.builder()
                .status(OrderStatus.CREATED)
                .build();

        assertThrows(IllegalStateException.class,
                () -> order.transitionTo(OrderStatus.PAID),
                "Order should throw IllegalStateException on invalid transition");
    }

    @Test
    @DisplayName("Order entity successfully transitions on valid transition")
    void testOrderEntitySuccessfullyTransitions() {
        Order order = Order.builder()
                .status(OrderStatus.CREATED)
                .build();

        assertDoesNotThrow(() -> order.transitionTo(OrderStatus.PENDING_PAYMENT),
                "Order should successfully transition from CREATED to PENDING_PAYMENT");

        assertEquals(OrderStatus.PENDING_PAYMENT, order.getStatus(),
                "Order status should be PENDING_PAYMENT after transition");
    }

}


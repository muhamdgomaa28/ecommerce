package com.ecommerce.payment.domain;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

/**
 * Order entity
 */
@Entity
@Table(name = "orders")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Order {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Enumerated(EnumType.STRING)
    private OrderStatus status;

    private UUID cartId;
    private BigDecimal totalAmount;

    @Version
    private Long version; // Optimistic locking for concurrent access

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @JoinColumn(name = "order_id")
    private List<PaymentAttempt> paymentAttempts = new ArrayList<>();

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        if (status == null) {
            status = OrderStatus.CREATED;
        }
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    /**
     * Transition order to a new status with validation
     * Throws IllegalStateException if transition is invalid
     */
    public void transitionTo(OrderStatus newStatus) {
        if (!OrderStatus.isValidTransition(this.status, newStatus)) {
            throw new IllegalStateException(
                    String.format("Invalid transition from %s to %s", this.status, newStatus));
        }
        this.status = newStatus;
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * Start payment - creates payment attempt and moves order to PENDING_PAYMENT
     * Prevents duplicate active payments
     */
    public void startPayment(String paymentIntentId) {
        // Check for existing active payment
        boolean hasActivePayment = paymentAttempts.stream()
                .anyMatch(attempt -> attempt.getStatus() == PaymentAttemptStatus.PENDING);

        if (hasActivePayment) {
            throw new IllegalStateException("Cannot start payment - another payment is already pending");
        }

        // Create new payment attempt
        PaymentAttempt attempt = PaymentAttempt.builder()
                .paymentIntentId(paymentIntentId)
                .status(PaymentAttemptStatus.PENDING)
                .createdAt(LocalDateTime.now())
                .build();

        paymentAttempts.add(attempt);
        transitionTo(OrderStatus.PENDING_PAYMENT);
    }

    /**
     * Confirm payment - idempotent webhook handler
     * Returns true if state changed, false if already confirmed (idempotent)
     */
    public boolean confirmPayment(String paymentIntentId) {
        // Find the payment attempt
        PaymentAttempt attempt = paymentAttempts.stream()
                .filter(a -> a.getPaymentIntentId().equals(paymentIntentId))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Payment attempt not found: " + paymentIntentId));

        // If already confirmed, return false (idempotent - no state change)
        if (attempt.getStatus() == PaymentAttemptStatus.CONFIRMED) {
            return false;
        }

        // If in different state, validate and update
        if (attempt.getStatus() != PaymentAttemptStatus.PENDING) {
            throw new IllegalStateException(
                    String.format("Cannot confirm payment in state: %s", attempt.getStatus()));
        }

        attempt.setStatus(PaymentAttemptStatus.CONFIRMED);
        attempt.setConfirmedAt(LocalDateTime.now());
        transitionTo(OrderStatus.PAID);
        return true;
    }

    /**
     * Mark payment as failed
     * Returns true if state changed, false if already failed (idempotent)
     */
    public boolean failPayment(String paymentIntentId) {
        PaymentAttempt attempt = paymentAttempts.stream()
                .filter(a -> a.getPaymentIntentId().equals(paymentIntentId))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Payment attempt not found: " + paymentIntentId));

        // If already failed, return false (idempotent)
        if (attempt.getStatus() == PaymentAttemptStatus.FAILED) {
            return false;
        }

        if (attempt.getStatus() != PaymentAttemptStatus.PENDING) {
            throw new IllegalStateException(
                    String.format("Cannot fail payment in state: %s", attempt.getStatus()));
        }

        attempt.setStatus(PaymentAttemptStatus.FAILED);
        attempt.setFailedAt(LocalDateTime.now());
        transitionTo(OrderStatus.PAYMENT_FAILED);
        return true;
    }

    public Optional<PaymentAttempt> getLatestPaymentAttempt() {
        return paymentAttempts.stream()
                .max(Comparator.comparing(PaymentAttempt::getCreatedAt));
    }
}


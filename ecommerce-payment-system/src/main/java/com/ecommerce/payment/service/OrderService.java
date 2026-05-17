package com.ecommerce.payment.service;

import com.ecommerce.payment.domain.Order;
import com.ecommerce.payment.domain.OrderStatus;
import com.ecommerce.payment.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Order Service - handles order operations and state transitions
 *
 * Key responsibilities:
 * 1. Create orders from carts
 * 2. Manage order state machine
 * 3. Handle payments with idempotency
 * 4. Prevent double payments
 * 5. Process idempotent webhooks
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OrderService {
    private final OrderRepository orderRepository;

    // Idempotency store for webhook processing
    // In production, this would be persistent (cache or database)
    private final Map<String, Boolean> webhookIdempotencyStore = new ConcurrentHashMap<>();


    @Transactional
    public Order createOrderFromCart(UUID cartId, BigDecimal totalAmount) {
        Order order = Order.builder()
                .cartId(cartId)
                .totalAmount(totalAmount)
                .status(OrderStatus.CREATED)
                .build();

        Order saved = orderRepository.save(order);
        log.info("Created order {} from cart {} with amount: {}", saved.getId(), cartId, totalAmount);
        return saved;
    }

    /**
     * Get order by ID
     */
    @Transactional(readOnly = true)
    public Order getOrder(UUID orderId) {
        return orderRepository.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Order not found: " + orderId));
    }

    /**
     * Start payment for an order
     * Rules:
     * - Only one active payment per order
     * - Transitions order to PENDING_PAYMENT
     */
    @Transactional
    public Order startPayment(UUID orderId, String paymentIntentId) {
        Order order = getOrder(orderId);

        try {
            order.startPayment(paymentIntentId);
            Order updated = orderRepository.save(order);
            log.info("Started payment for order {}: paymentIntentId={}", orderId, paymentIntentId);
            return updated;
        } catch (IllegalStateException e) {
            log.warn("Cannot start payment for order {}: {}", orderId, e.getMessage());
            throw e;
        }
    }

    @Transactional
    public Order handlePaymentConfirmed(String paymentIntentId, String idempotencyKey) {
        log.info("Processing payment confirmed webhook: paymentIntentId={}, idempotencyKey={}", paymentIntentId, idempotencyKey);

        // Check if this webhook was already processed
        if (webhookIdempotencyStore.containsKey(idempotencyKey)) {
            log.info("Webhook already processed (idempotent): {}", idempotencyKey);
            // Return the order, but return early
            return findOrderByPaymentIntentId(paymentIntentId);
        }

        try {
            Order order = findOrderByPaymentIntentId(paymentIntentId);

            // Try to confirm payment (also idempotent within order)
            boolean stateChanged = order.confirmPayment(paymentIntentId);

            if (stateChanged) {
                Order updated = orderRepository.save(order);
                webhookIdempotencyStore.put(idempotencyKey, true);
                log.info("Order {} transitioned to PAID", order.getId());
                return updated;
            } else {
                // Payment was already confirmed - this is a duplicate webhook
                log.info("Order {} already in PAID state - duplicate webhook", order.getId());
                webhookIdempotencyStore.put(idempotencyKey, true);
                return order;
            }
        } catch (Exception e) {
            log.error("Error processing payment confirmed webhook: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to process payment webhook", e);
        }
    }

    /**
     * Handle payment failed webhook (idempotent)
     *
     * Allows retry of payment
     */
    @Transactional
    public Order handlePaymentFailed(String paymentIntentId, String idempotencyKey) {
        log.info("Processing payment failed webhook: paymentIntentId={}, idempotencyKey={}", paymentIntentId, idempotencyKey);

        // Check if this webhook was already processed
        if (webhookIdempotencyStore.containsKey(idempotencyKey)) {
            log.info("Webhook already processed (idempotent): {}", idempotencyKey);
            return findOrderByPaymentIntentId(paymentIntentId);
        }

        try {
            Order order = findOrderByPaymentIntentId(paymentIntentId);

            boolean stateChanged = order.failPayment(paymentIntentId);

            if (stateChanged) {
                Order updated = orderRepository.save(order);
                webhookIdempotencyStore.put(idempotencyKey, true);
                log.info("Order {} transitioned to PAYMENT_FAILED", order.getId());
                return updated;
            } else {
                log.info("Order {} already failed - duplicate webhook", order.getId());
                webhookIdempotencyStore.put(idempotencyKey, true);
                return order;
            }
        } catch (Exception e) {
            log.error("Error processing payment failed webhook: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to process payment webhook", e);
        }
    }

    /**
     * Find order by payment intent ID (search through payment attempts)
     */
    private Order findOrderByPaymentIntentId(String paymentIntentId) {
        // In production, this would be a database query with JOIN on payment_attempts
        // For now, doing an inefficient search
        List<Order> allOrders = orderRepository.findAll();
        return allOrders.stream()
                .filter(order -> order.getPaymentAttempts().stream()
                        .anyMatch(attempt -> attempt.getPaymentIntentId().equals(paymentIntentId)))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Order not found for payment: " + paymentIntentId));
    }
}


package com.ecommerce.payment.api.controller;

import com.ecommerce.payment.api.dto.OrderResponse;
import com.ecommerce.payment.api.dto.StartPaymentRequest;
import com.ecommerce.payment.domain.Cart;
import com.ecommerce.payment.domain.Order;
import com.ecommerce.payment.service.CartService;
import com.ecommerce.payment.service.OrderService;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.UUID;

/**
 * Order REST Controller
 * Endpoints for order management and payment operations
 */
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class OrderController {
    private static final Logger log = LoggerFactory.getLogger(OrderController.class);
    private final CartService cartService;
    private final OrderService orderService;

    /**
     * POST /carts/{cartId}/checkout - Create order from cart
     * Transitions cart from modifiable to locked state
     * Creates order in CREATED state
     */
    @PostMapping("/carts/{cartId}/checkout")
    public ResponseEntity<OrderResponse> checkout(@PathVariable UUID cartId) {
        log.info("Checkout requested for cart: {}", cartId);

        try {
            // Get cart
            Cart cart = cartService.getCart(cartId);

            if (cart.isEmpty()) {
                log.warn("Cannot checkout empty cart: {}", cartId);
                return ResponseEntity.badRequest().build();
            }

            if (cart.isLocked()) {
                log.warn("Cannot checkout already locked cart: {}", cartId);
                return ResponseEntity.badRequest().build();
            }

            // Lock cart
            cartService.lockCart(cartId);

            // Create order
            Order order = orderService.createOrderFromCart(cartId, cart.getTotalPrice());

            log.info("Order created from cart {}: orderId={}, amount={}",
                    cartId, order.getId(), order.getTotalAmount());

            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(mapOrderResponse(order));
        } catch (IllegalArgumentException e) {
            log.error("Invalid cart: {}", e.getMessage());
            return ResponseEntity.badRequest().build();
        }
    }

    @GetMapping("/orders/{orderId}")
    public ResponseEntity<OrderResponse> getOrder(@PathVariable UUID orderId) {
        try {
            Order order = orderService.getOrder(orderId);
            return ResponseEntity.ok(mapOrderResponse(order));
        } catch (IllegalArgumentException e) {
            log.error("Order not found: {}", orderId);
            return ResponseEntity.notFound().build();
        }
    }

    /**
     * POST /orders/{orderId}/payment/start - Start payment
     * Transitions order from CREATED to PENDING_PAYMENT
     * Prevents duplicate active payments
     */
    @PostMapping("/orders/{orderId}/payment/start")
    public ResponseEntity<OrderResponse> startPayment(
            @PathVariable UUID orderId,
            @RequestBody StartPaymentRequest request) {
        log.info("Payment start requested for order: {}", orderId);

        try {
            // Generate payment intent ID (in real system, from payment provider)
            String paymentIntentId = "pi_" + UUID.randomUUID().toString().substring(0, 24);

            Order order = orderService.startPayment(orderId, paymentIntentId);

            log.info("Payment started for order {}: paymentIntentId={}", orderId, paymentIntentId);

            return ResponseEntity.ok(mapOrderResponse(order));
        } catch (IllegalStateException e) {
            log.warn("Cannot start payment: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.CONFLICT).build();
        } catch (IllegalArgumentException e) {
            log.error("Order not found: {}", e.getMessage());
            return ResponseEntity.notFound().build();
        }
    }

    /**
     * Map domain Order to response DTO
     */
    private OrderResponse mapOrderResponse(Order order) {
        return OrderResponse.builder()
                .id(order.getId())
                .status(order.getStatus())
                .cartId(order.getCartId())
                .totalAmount(order.getTotalAmount())
                .build();
    }
}


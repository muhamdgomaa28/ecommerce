package com.ecommerce.payment.integration;

import com.ecommerce.payment.domain.Cart;
import com.ecommerce.payment.domain.Order;
import com.ecommerce.payment.domain.OrderStatus;
import com.ecommerce.payment.repository.CartRepository;
import com.ecommerce.payment.repository.OrderRepository;
import com.ecommerce.payment.service.CartService;
import com.ecommerce.payment.service.OrderService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Integration tests
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class HappyPathIntegrationTest {

    @Autowired
    private CartService cartService;

    @Autowired
    private OrderService orderService;

    @Autowired
    private CartRepository cartRepository;

    @Autowired
    private OrderRepository orderRepository;

    private UUID cartId;
    private UUID orderId;

    @BeforeEach
    void setup() {
        // Create and setup cart
        Cart cart = cartService.createCart();
        cartId = cart.getId();
    }

 /*   @Test
    @Deprecated
    @DisplayName("Complete happy path: Create cart → Add items → Checkout → Payment → PAID")
    void testCompleteHappyPath() {
        // Step 1: Add items to cart
        cartService.addItemToCart(cartId, AddItemTestBuilder.create()
                .productId("LAPTOP-001")
                .quantity(1)
                .price(new BigDecimal("999.99"))
                .build());

        cartService.addItemToCart(cartId, AddItemTestBuilder.create()
                .productId("MOUSE-001")
                .quantity(2)
                .price(new BigDecimal("29.99"))
                .build());

        Cart cartAfterItems = cartService.getCart(cartId);
        assertEquals(2, cartAfterItems.getItems().size());
        assertEquals(new BigDecimal("1059.97"), cartAfterItems.getTotalPrice());
        assertFalse(cartAfterItems.isLocked());

        // Step 2: Checkout (creates order)
        Order order = orderService.createOrderFromCart(cartId, cartAfterItems.getTotalPrice());
        cartService.lockCart(cartId);

        orderId = order.getId();
        assertEquals(OrderStatus.CREATED, order.getStatus());
        assertEquals(new BigDecimal("1059.97"), order.getTotalAmount());

        // Step 3: Verify cart is locked
        Cart lockedCart = cartService.getCart(cartId);
        assertTrue(lockedCart.isLocked());

        // Step 4: Start payment
        Order pendingOrder = orderService.startPayment(orderId, "pi_test_12345");
        assertEquals(OrderStatus.PENDING_PAYMENT, pendingOrder.getStatus());
        assertEquals(1, pendingOrder.getPaymentAttempts().size());

        // Step 5: Handle webhook - payment confirmed
        Order paidOrder = orderService.handlePaymentConfirmed("pi_test_12345", "idempotency_key_1");
        assertEquals(OrderStatus.PAID, paidOrder.getStatus());

        // Step 6: Verify final state in database
        Order finalOrder = orderRepository.findById(orderId).orElseThrow();
        assertEquals(OrderStatus.PAID, finalOrder.getStatus());
        assertEquals(1, finalOrder.getPaymentAttempts().size());
    }

    } */
}
/**
 * Test builder for AddItemRequest
 */
class AddItemTestBuilder {
    private String productId;
    private int quantity;
    private BigDecimal price;

    static AddItemTestBuilder create() {
        return new AddItemTestBuilder();
    }

    AddItemTestBuilder productId(String productId) {
        this.productId = productId;
        return this;
    }

    AddItemTestBuilder quantity(int quantity) {
        this.quantity = quantity;
        return this;
    }

    AddItemTestBuilder price(BigDecimal price) {
        this.price = price;
        return this;
    }

    com.ecommerce.payment.api.dto.AddItemRequest build() {
        return com.ecommerce.payment.api.dto.AddItemRequest.builder()
                .productId(productId)
                .quantity(quantity)
                .price(price)
                .build();
    }
}


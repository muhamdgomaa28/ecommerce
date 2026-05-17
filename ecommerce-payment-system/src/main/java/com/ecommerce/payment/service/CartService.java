package com.ecommerce.payment.service;

import com.ecommerce.payment.api.dto.AddItemRequest;
import com.ecommerce.payment.domain.Cart;
import com.ecommerce.payment.repository.CartRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.UUID;

/**
 * Cart Service - handles cart operations
 * Rules:
 * - Items can be added/removed before checkout
 * - Checkout locks the cart
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CartService {
    private final CartRepository cartRepository;

    /**
     * Create a new empty cart
     */
    @Transactional
    public Cart createCart() {
        Cart cart = Cart.builder()
                .locked(false)
                .build();
        Cart saved = cartRepository.save(cart);
        log.info("Created new cart: {}", saved.getId());
        return saved;
    }

    /**
     * Add item to cart
     */
    @Transactional
    public Cart addItemToCart(UUID cartId, AddItemRequest request) {
        Cart cart = cartRepository.findById(cartId)
                .orElseThrow(() -> new IllegalArgumentException("Cart not found: " + cartId));

        cart.addItem(request.getProductId(), request.getQuantity(), request.getPrice());
        Cart updated = cartRepository.save(cart);
        log.info("Added item to cart {}: productId={}, quantity={}", cartId, request.getProductId(), request.getQuantity());
        return updated;
    }

    /**
     * Get cart by ID
     */
    @Transactional(readOnly = true)
    public Cart getCart(UUID cartId) {
        return cartRepository.findById(cartId)
                .orElseThrow(() -> new IllegalArgumentException("Cart not found: " + cartId));
    }

    @Transactional
    public Cart removeItemFromCart(UUID cartId, String productId) {
        Cart cart = cartRepository.findById(cartId)
                .orElseThrow(() -> new IllegalArgumentException("Cart not found: " + cartId));

        cart.removeItem(productId);
        Cart updated = cartRepository.save(cart);
        log.info("Removed item from cart {}: productId={}", cartId, productId);
        return updated;
    }

    /**
     * Lock cart for checkout
     */
    @Transactional
    public void lockCart(UUID cartId) {
        Cart cart = cartRepository.findById(cartId)
                .orElseThrow(() -> new IllegalArgumentException("Cart not found: " + cartId));
        cart.lock();
        cartRepository.save(cart);
        log.info("Locked cart: {}", cartId);
    }
}


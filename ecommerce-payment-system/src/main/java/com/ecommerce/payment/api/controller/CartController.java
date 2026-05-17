package com.ecommerce.payment.api.controller;

import com.ecommerce.payment.api.dto.AddItemRequest;
import com.ecommerce.payment.domain.Cart;
import com.ecommerce.payment.service.CartService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Collections;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Cart REST Controller
 * Endpoints for cart management
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/carts")
@RequiredArgsConstructor
public class CartController {
    private final CartService cartService;

    /**
     * POST /carts - Create new cart
     */
    @PostMapping
    public ResponseEntity<CartResponse> createCart() {
        Cart cart = cartService.createCart();
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(mapCartResponse(cart));
    }

    /**
     * POST /carts/{cartId}/items - Add item to cart
     */
    @PostMapping("/{cartId}/items")
    public ResponseEntity<CartResponse> addItem(
            @PathVariable UUID cartId,
            @RequestBody AddItemRequest request) {
        Cart cart = cartService.addItemToCart(cartId, request);
        return ResponseEntity.ok(mapCartResponse(cart));
    }

    /**
     * GET /carts/{cartId} - Get cart
     */
    @GetMapping("/{cartId}")
    public ResponseEntity<CartResponse> getCart(@PathVariable UUID cartId) {
        Cart cart = cartService.getCart(cartId);
        return ResponseEntity.ok(mapCartResponse(cart));
    }

    /**
     * DELETE /carts/{cartId}/items/{productId} - Remove item from cart
     */
    @DeleteMapping("/{cartId}/items/{productId}")
    public ResponseEntity<CartResponse> removeItem(
            @PathVariable UUID cartId,
            @PathVariable String productId) {
        Cart cart = cartService.removeItemFromCart(cartId, productId);
        return ResponseEntity.ok(mapCartResponse(cart));
    }

    private CartResponse mapCartResponse(Cart cart) {
        return CartResponse.builder()
                .id(cart.getId())
                .items(cart.getItems() != null ? cart.getItems().stream()
                        .map(item -> ItemResponse.builder()
                                .productId(item.getProductId())
                                .quantity(item.getQuantity())
                                .price(item.getPrice())
                                .build())
                        .collect(Collectors.toList()) : Collections.emptyList())
                .totalPrice(cart.getTotalPrice())
                .locked(cart.isLocked())
                .build();
    }

}


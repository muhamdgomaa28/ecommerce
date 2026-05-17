package com.ecommerce.payment.domain;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

/**
 * Cart entity - represents user's shopping cart
 * Rules:
 * - Items can be modified before checkout
 * - Checkout locks the cart
 */
@Entity
@Table(name = "carts")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Cart {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @JoinColumn(name = "cart_id")
    private Set<CartItem> items = new HashSet<>();

    private boolean locked;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public void addItem(String productId, int quantity, BigDecimal price) {
        if (locked) {
            throw new IllegalStateException("Cannot modify locked cart");
        }

        CartItem existingItem = items.stream()
                .filter(item -> item.getProductId().equals(productId))
                .findFirst()
                .orElse(null);

        if (existingItem != null) {
            existingItem.setQuantity(existingItem.getQuantity() + quantity);
        } else {
            items.add(CartItem.builder()
                    .productId(productId)
                    .quantity(quantity)
                    .price(price)
                    .build());
        }
        updatedAt = LocalDateTime.now();
    }

    /**
     * Remove item from cart (allowed only if cart is not locked)
     */
    public void removeItem(String productId) {
        if (locked) {
            throw new IllegalStateException("Cannot modify locked cart");
        }
        items.removeIf(item -> item.getProductId().equals(productId));
        updatedAt = LocalDateTime.now();
    }

    /**
     * Calculate total price of cart
     */
    public BigDecimal getTotalPrice() {
        return items != null ?  items.stream()
                .map(item -> item.getPrice().multiply(BigDecimal.valueOf(item.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add): BigDecimal.valueOf(0);
    }

    public void lock() {
        locked = true;
        updatedAt = LocalDateTime.now();
    }

    public boolean isEmpty() {
        return items.isEmpty();
    }
}


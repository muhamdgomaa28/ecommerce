package com.ecommerce.payment.api.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;

/**
 * Request to add item to cart
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AddItemRequest {
    private String productId;
    private int quantity;
    private BigDecimal price;
}


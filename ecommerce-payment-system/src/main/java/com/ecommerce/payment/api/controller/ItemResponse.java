package com.ecommerce.payment.api.controller;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;

/**
 * Item response DTO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ItemResponse {
    private String productId;
    private int quantity;
    private BigDecimal price;
}


package com.ecommerce.payment.api.dto;

import com.ecommerce.payment.domain.OrderStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;
import java.util.UUID;

/**
 * Response containing order information
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OrderResponse {
    private UUID id;
    private OrderStatus status;
    private UUID cartId;
    private BigDecimal totalAmount;
}


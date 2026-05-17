package com.ecommerce.payment.api.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Request to start payment
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StartPaymentRequest {
    private String paymentMethodId;
}


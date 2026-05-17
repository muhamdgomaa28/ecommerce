# Architecture

## Overview

Basic e-commerce payment system with Spring Boot. Handles carts, orders, and payment processing.

## Structure

### Domain
- `Order` - Represents a checkout with state (CREATED, PENDING_PAYMENT, PAID, PAYMENT_FAILED)
- `Cart` - Shopping cart with items
- `CartItem` - Individual item in cart
- `PaymentAttempt` - Tracks payment history for orders

### Services
- `OrderService` - Order operations
- `CartService` - Cart operations
- `MockPaymentProvider` - Simulates payment processing

### API
- `CartController` - Cart endpoints
- `OrderController` - Order endpoints
- `PaymentController` - Payment webhook endpoint

## Key Features

### Order State Machine
```
CREATED -> PENDING_PAYMENT -> PAID
             |
             v
        PAYMENT_FAILED
```

### Idempotent Webhooks
Uses idempotency keys to prevent processing duplicate webhooks.

### Optimistic Locking
Order entity uses @Version for concurrent updates.

### Cart Locking
Cart locked during checkout to prevent modifications.

## Database
Uses H2 in-memory database with JPA entities.

## Testing
Includes unit and integration tests for core functionality.


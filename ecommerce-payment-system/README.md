# E-Commerce Payment System

A Spring Boot backend for handling orders and payments.

## Prerequisites
- Java 17+
- Maven 3.8+

## Build

```bash
mvn clean install
```

## Run

```bash
mvn spring-boot:run
```

Server runs on http://localhost:8080

## API Endpoints

### Carts
- `POST /api/v1/carts` - Create a new cart
- `GET /api/v1/carts/{cartId}` - Get cart details
- `POST /api/v1/carts/{cartId}/items` - Add item to cart
- `DELETE /api/v1/carts/{cartId}/items/{productId}` - Remove item

### Orders
- `POST /api/v1/carts{cartId}/checkout` - Create order from cart
- `GET /api/v1/orders/{orderId}` - Get order details
- `POST /api/v1/orders/{orderId}/payments` - Start payment

### Payments
- `POST /api/v1/payments/webhook` - Webhook for payment updates

## Testing

Run tests with:
```bash
mvn test
```

## Database

Uses H2 in-memory database for development.


# Mobile Order REST API (`exam_67130500006`)

Spring Boot 3.5.7 (Java 17+) RESTful API for managing customers, orders, and order details backed by an in-memory H2 database (`exam` profile).

## Requirements

- Java 17 or newer
- Maven / Maven Wrapper (`./mvnw`)

## Running the Application

```bash
./mvnw spring-boot:run
```

By default `application.properties` activates the `exam` profile and sets `exam.student-id=67130500006`.

Base URL: `http://localhost:8080/api/v1/67130500006`

## Endpoints

### Products (Starter Read-Only)
- `GET /api/v1/67130500006/products` — List all seeded products

### Customers
- `GET /api/v1/67130500006/customers` — List all customers sorted by `id` ascending
- `GET /api/v1/67130500006/customers/{id}` — Get a single customer by `id`
- `POST /api/v1/67130500006/customers` — Create a new customer (`201 Created` + `Location`)
- `PUT /api/v1/67130500006/customers/{id}` — Full replace of a customer by `id`
- `DELETE /api/v1/67130500006/customers/{id}` — Delete a customer without orders (`204 No Content`)

### Orders
- `GET /api/v1/67130500006/orders` — List all orders (optional filters: `customerId`, `minTotal`) sorted by `id` ascending
- `GET /api/v1/67130500006/orders/{id}` — Get a single order with customer summary and items
- `POST /api/v1/67130500006/orders` — Create an order with items and calculated totals (`201 Created` + `Location`)
- `DELETE /api/v1/67130500006/orders/{id}` — Delete an order and its line details (`204 No Content`)

## Running Tests

```bash
./mvnw test
```

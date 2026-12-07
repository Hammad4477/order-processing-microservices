# Order Processing Microservices

![CI](https://github.com/Hammad4477/order-processing-microservices/actions/workflows/ci.yml/badge.svg)
![Java](https://img.shields.io/badge/Java-21-orange)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.5-brightgreen)
![Kafka](https://img.shields.io/badge/Apache%20Kafka-3.9-black)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-16-blue)

An event-driven order system built with **Spring Boot microservices** that talk to each other through
**Apache Kafka**. A customer places an order, the inventory service reserves stock, and the customer is
notified, without any service calling another directly.

## Architecture

```mermaid
flowchart LR
    C[Client] -->|REST| G[API Gateway :8080]
    G --> O[order-service :8081]
    G --> I[inventory-service :8082]
    G --> N[notification-service :8083]

    O -- orders.created --> K[(Kafka)]
    K -- orders.created --> I
    I -- inventory.results --> K
    K -- inventory.results --> O
    O -- orders.status --> K
    K -- orders.status --> N

    O --- PO[(PostgreSQL: orders)]
    I --- PI[(PostgreSQL: inventory)]
```

### Order flow

1. `POST /api/orders` saves the order as **PENDING** and publishes `OrderCreatedEvent`.
2. **inventory-service** locks the product rows, reserves all lines or none, and publishes `InventoryResultEvent`.
3. **order-service** marks the order **CONFIRMED** or **REJECTED** and publishes `OrderStatusChangedEvent`.
4. **notification-service** builds the customer message (kept in memory for the demo, viewable over REST).

| Service | Responsibility | Storage |
|---|---|---|
| `api-gateway` | Single entry point, routes `/api/**` (Spring Cloud Gateway) | none |
| `order-service` | Order REST API, order lifecycle | PostgreSQL `orders` |
| `inventory-service` | Stock levels, reservations | PostgreSQL `inventory` |
| `notification-service` | Customer notifications | in memory |
| `common-events` | Shared event records and topic names | n/a |

## Design decisions

- **Database per service.** Each service owns its schema (managed by Flyway); no service reads another's tables.
- **Publish after commit.** Events are published from a `@TransactionalEventListener`, so other services never hear about an order that was rolled back.
- **Idempotent consumers.** Kafka delivers at least once. Inventory records every processed order and replays the stored result for duplicates; orders only change status from `PENDING`.
- **No overselling.** Stock rows are locked with `SELECT ... FOR UPDATE` (`@Lock(PESSIMISTIC_WRITE)`) in a fixed order to avoid deadlocks.
- **Ordering per order.** The order id is the Kafka message key, so all events for one order go to the same partition.
- **Failure handling.** Listeners retry 3 times, then send the message to a dead letter topic (`<topic>.DLT`).
- **Errors as RFC 7807.** REST errors are returned as `ProblemDetail` JSON with per-field validation messages.

## Tech stack

Java 21, Spring Boot 3.5, Spring Data JPA (Hibernate), Spring Kafka, Spring Cloud Gateway, PostgreSQL 16,
Flyway, Apache Kafka 3.9 (KRaft, no ZooKeeper), Docker Compose, springdoc OpenAPI (Swagger UI),
JUnit 5, Mockito, MockMvc, GitHub Actions.

## Run it

Requirements: Docker. Everything else runs in containers.

```bash
docker compose up --build
```

Then try it through the gateway:

```bash
# Place an order that can be filled
curl -X POST localhost:8080/api/orders -H "Content-Type: application/json" -d '{
  "customerEmail": "ali@example.com",
  "items": [ { "sku": "KB-101", "quantity": 2, "unitPrice": 49.99 } ]
}'

# Place an order that is larger than the stock (MN-303 has 5)
curl -X POST localhost:8080/api/orders -H "Content-Type: application/json" -d '{
  "customerEmail": "sara@example.com",
  "items": [ { "sku": "MN-303", "quantity": 10, "unitPrice": 199.00 } ]
}'

curl localhost:8080/api/orders/1        # CONFIRMED
curl localhost:8080/api/orders/2        # REJECTED, with the reason
curl localhost:8080/api/inventory       # stock went down for KB-101 only
curl localhost:8080/api/notifications   # one message per order
```

Swagger UI: http://localhost:8081/swagger-ui.html (orders) and http://localhost:8082/swagger-ui.html (inventory).

### Run a service from the IDE

```bash
docker compose up -d postgres kafka
mvn -pl order-service -am spring-boot:run
```

## Tests

```bash
mvn test
```

Unit tests cover the order domain rules, the order and inventory services (Mockito), and the REST layer
(MockMvc), including validation errors, duplicate events and all-or-nothing reservation.

## API

| Method | Path | Description |
|---|---|---|
| POST | `/api/orders` | Place an order (returns 201 + `Location`) |
| GET | `/api/orders/{id}` | Order with its lines |
| GET | `/api/orders?customerEmail=` | Customer's orders, paged, newest first |
| GET | `/api/inventory` | All products and stock |
| GET | `/api/inventory/{sku}` | One product |
| POST | `/api/inventory/{sku}/restock` | Add stock |
| GET | `/api/notifications` | Latest 100 notifications |

## Possible next steps

- Transactional outbox table, so the event survives a crash between commit and publish
- Payment service as a further saga step, with compensation (release stock) on failure
- Authentication at the gateway (OAuth2 / JWT)
- Kubernetes manifests and distributed tracing (Micrometer + Zipkin)

## License

MIT

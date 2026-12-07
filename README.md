# Shipment Tracking API

![CI](https://github.com/Hammad4477/shipment-tracking-api/actions/workflows/ci.yml/badge.svg)
![Java](https://img.shields.io/badge/Java-21-orange)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.5-brightgreen)
![Coverage](https://img.shields.io/badge/coverage-96%25-brightgreen)

A secure REST API for a courier company: customers book shipments, couriers record pickups and hub scans,
and anyone can follow a parcel with its tracking number. Built with **Spring Boot, Spring Security (JWT),
Spring AOP, Spring Data JPA and PostgreSQL**.

## Features

- **JWT authentication** with Spring Security's OAuth2 resource server (stateless, HS256-signed tokens, BCrypt passwords)
- **Role-based access**: `CUSTOMER` books and sees own shipments, `AGENT` records scans, `ADMIN` manages roles and reads the audit log
- **Shipment lifecycle as a state machine**: invalid jumps (e.g. `CREATED` to `DELIVERED`) are rejected with `409 Conflict`
- **Audit logging with Spring AOP**: a custom `@Audited` annotation plus an aspect records who did what; the target is a SpEL expression such as `#trackingNumber + ' -> ' + #request.status()`
- **Slow-request logging** with an `@Around` aspect on all controllers
- **Public tracking endpoint** that leaves out names and phone numbers
- **Search with filters and paging** built from JPA `Specification`s
- **Optimistic locking** (`@Version`) so two agents cannot overwrite each other's update
- **Flyway** schema migrations, **RFC 7807** error responses, **OpenAPI / Swagger UI** with a Bearer "Authorize" button

## Shipment lifecycle

```mermaid
stateDiagram-v2
    [*] --> CREATED
    CREATED --> PICKED_UP
    CREATED --> CANCELLED
    PICKED_UP --> IN_TRANSIT
    IN_TRANSIT --> IN_TRANSIT: hub scan
    IN_TRANSIT --> OUT_FOR_DELIVERY
    OUT_FOR_DELIVERY --> DELIVERED
    OUT_FOR_DELIVERY --> DELIVERY_FAILED
    DELIVERY_FAILED --> OUT_FOR_DELIVERY: retry
    DELIVERY_FAILED --> RETURNED
    DELIVERED --> [*]
    RETURNED --> [*]
    CANCELLED --> [*]
```

## Project structure

```
src/main/java/io/github/hammad4477/shipment
├── auth/        users, roles, login/register, JWT issuing
├── audit/       @Audited annotation, AuditAspect, PerformanceLoggingAspect, audit API
├── config/      SecurityConfig (filter chain, JWT encoder/decoder), OpenAPI
├── shipment/    entity + state machine, service, specifications, controller
└── common/      exceptions and the global ProblemDetail handler
```

## Run it

```bash
docker compose up --build
```

Swagger UI: http://localhost:8080/swagger-ui.html

A first admin is created on startup (`admin@shiptrack.local` / `Admin12345!`, override with
`ADMIN_EMAIL` and `ADMIN_PASSWORD`).

### Try it with curl

```bash
# 1. Sign up and log in as a customer
curl -X POST localhost:8080/api/auth/register -H "Content-Type: application/json" \
  -d '{"email":"ali@example.com","password":"secret-pass-1","fullName":"Ali Raza"}'
TOKEN=$(curl -s -X POST localhost:8080/api/auth/login -H "Content-Type: application/json" \
  -d '{"email":"ali@example.com","password":"secret-pass-1"}' | jq -r .accessToken)

# 2. Book a shipment
curl -X POST localhost:8080/api/shipments -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
  -d '{"recipientName":"Ayesha Khan","recipientPhone":"+92 300 1234567","originCity":"Karachi","destinationCity":"Lahore","weightKg":2.5}'

# 3. Anyone can track it
curl localhost:8080/api/track/SHP-XXXXXXXX
```

## API

| Method | Path | Who | Description |
|---|---|---|---|
| POST | `/api/auth/register` | anyone | Create a customer account |
| POST | `/api/auth/login` | anyone | Get a JWT access token |
| POST | `/api/shipments` | customer, admin | Book a shipment |
| GET | `/api/shipments?status=&destinationCity=` | signed in | Search (customers see their own) |
| GET | `/api/shipments/{trackingNumber}` | owner, staff | Details and full history |
| POST | `/api/shipments/{trackingNumber}/events` | agent, admin | Record a scan or status change |
| POST | `/api/shipments/{trackingNumber}/cancel` | owner, staff | Cancel before pickup |
| GET | `/api/track/{trackingNumber}` | anyone | Public tracking |
| PUT | `/api/admin/users/{id}/role` | admin | Change a user's role |
| GET | `/api/admin/audit?action=` | admin | Audit log |

## Tests

```bash
mvn verify
```

- **Unit tests** for the state machine and tracking number format
- **Integration tests** that start the whole app against a real PostgreSQL container (**Testcontainers**) and call it over HTTP with real JWTs: the full delivery journey, access rules between customers, invalid transitions, validation errors and the audit trail
- **JaCoCo** coverage gate: the build fails below 80% line coverage (currently about 96%)

CI (GitHub Actions) runs all of the above and builds the Docker image on every push.

## Tech stack

Java 21, Spring Boot 3.5, Spring Security 6 (OAuth2 resource server, JWT), Spring AOP, Spring Data JPA /
Hibernate, PostgreSQL 16, Flyway, springdoc-openapi, JUnit 5, Testcontainers, MockMvc, JaCoCo, Docker,
GitHub Actions.

## License

MIT

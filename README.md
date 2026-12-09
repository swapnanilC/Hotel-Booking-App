<div align="center">

# airBnbApp | Hotel Booking Backend

**A Java-powered hotel reservation platform with dynamic pricing, secure authentication, host onboarding, inventory management, and Stripe-powered payments and refunds.**

![Java](https://img.shields.io/badge/Java-21-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.4.0-6DB33F?style=for-the-badge&logo=springboot&logoColor=white)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-16-4169E1?style=for-the-badge&logo=postgresql&logoColor=white)
![Docker](https://img.shields.io/badge/Docker-Compose-2496ED?style=for-the-badge&logo=docker&logoColor=white)
![Stripe](https://img.shields.io/badge/Stripe-Payments-635BFF?style=for-the-badge&logo=stripe&logoColor=white)
![JWT](https://img.shields.io/badge/JWT-Authentication-000000?style=for-the-badge&logo=jsonwebtokens)
![Maven](https://img.shields.io/badge/Maven-Build-C71A36?style=flat-square&logo=apachemaven)
![Flyway](https://img.shields.io/badge/Flyway-Migrations-CC0200?style=flat-square&logo=flyway)
![Swagger](https://img.shields.io/badge/OpenAPI-Swagger-85EA2D?style=flat-square&logo=swagger)
![AWS](https://img.shields.io/badge/AWS%20EC2-Deployment%20Target-FF9900?style=flat-square)
![GitHub Actions](https://img.shields.io/badge/GitHub%20Actions-Planned%20CI%2FCD-2088FF?style=flat-square&logo=githubactions&logoColor=white)

[Overview](#overview) • [Architecture](#architecture) • [Features](#features) • [API Reference](#api-reference) • [Getting Started](#getting-started) • [Deployment](#cloud-deployment--cicd)

</div>

---

## Overview

**airBnbApp** is an Airbnb-inspired REST API backend for a hotel booking marketplace. It brings together the business logic required to discover hotels, reserve available rooms, manage guests, process online payments, handle cancellations and refunds, and operate hotel properties through a dedicated management layer.

Beyond basic CRUD operations, the project explores practical backend engineering problems: concurrent inventory reservations, state-driven booking workflows, composable pricing rules, asynchronous payment events, refund retry safety, role-based authorization, relational data integrity and reproducible containerized environments.

The application is built as a modular, layered Spring Boot monolith. It exposes versioned APIs intended to be consumed by a separate web or mobile frontend. No frontend is included in this repository snapshot.

### Project at a glance

| Area | Implementation |
|---|---|
| Architecture | Layered REST backend / modular monolith |
| User roles | Guest, Hotel Manager, Super Admin |
| Reservation model | Date-wise room inventory with transactional reservations |
| Pricing | Strategy and Decorator patterns, hourly price recalculation |
| Payments | Stripe Checkout, signed webhooks, refund orchestration |
| Data | PostgreSQL, Spring Data JPA, Flyway |
| Delivery | Multi-stage Docker build and Docker Compose |
| API testing | Manually tested by project developer; basic Spring Boot context test included |
| Cloud delivery | AWS EC2 and automated GitHub Actions pipeline designed as deployment targets; live deployment not yet verified |

## Features

| Module | Capabilities |
|---|---|
| Authentication | User signup, login, JWT access and refresh tokens, BCrypt password hashing |
| User management | Profile viewing and updates, booking history, reusable guest records |
| Hotel discovery | City and date-range search, room count filtering, pagination, hotel and room pricing information |
| Booking engine | Availability validation, pessimistic database locking, temporary reservations, guest association, booking status tracking |
| Hotel management | Create, view, edit, delete and activate hotels; manage owned properties |
| Room management | Create, update, retrieve and delete room types within a hotel |
| Inventory management | Daily inventory records, available/reserved/booked counts, closure controls and surge factors |
| Dynamic pricing | Base price, configurable surge, occupancy, booking urgency and holiday pricing rules |
| Payment integration | Stripe-hosted checkout in INR, payment session tracking and webhook-driven confirmation |
| Cancellation and refund | Refund attempt tracking, Stripe idempotency keys, pending/success/failed refund states, inventory restoration on successful refund |
| Host onboarding | Business applications, application history, approval/rejection, duplicate pending application prevention |
| Super administration | Review and filter host applications; promote approved applicants to hotel manager |
| Hotel reporting | Confirmed booking count, total confirmed booking revenue and average revenue over a selected period |
| API infrastructure | Swagger/OpenAPI, DTO mapping, centralized response and exception handling |

## Architecture

```mermaid
flowchart TD
    A[Web / Mobile Client / Postman] --> B[Spring Boot REST API]
    B --> C[Spring Security and JWT Filter]
    C --> D[REST Controllers]
    D --> E[Service Layer]
    E --> F[Spring Data JPA Repositories]
    F --> G[(PostgreSQL)]
    E --> H[Dynamic Pricing Engine]
    E --> I[Stripe Checkout and Refund API]
    I --> J[Stripe Webhook Controller]
    J --> E
    K[Hourly Pricing Scheduler] --> H
    K --> F
    L[Flyway Migrations] --> G
```

### Architectural responsibilities

| Layer | Responsibility |
|---|---|
| Controller | HTTP routing, request handling and response DTOs |
| Service | Business rules, orchestration and transaction boundaries |
| Repository | Persistence, JPQL queries, pagination and database locking |
| Entity | Relational domain model and associations |
| DTO | API-facing request and response contracts |
| Security | Authentication, JWT verification, password hashing and route-based permissions |
| Strategy | Composable inventory pricing algorithms |
| Advice | Standard API responses and exception handling |
| Configuration | Swagger, Stripe, CORS and ModelMapper setup |

## Technology Stack

| Technology | Purpose |
|---|---|
| Java 21 | Core programming language |
| Spring Boot 3.4.0 | Application framework |
| Spring MVC | REST API development |
| Spring Security | Stateless authentication and access control |
| JJWT 0.12.6 | JWT creation and verification |
| Spring Data JPA / Hibernate | ORM, repositories and transactions |
| PostgreSQL 16 | Relational database |
| Flyway | Versioned database migrations |
| Stripe Java SDK 28.2.0 | Checkout sessions, payments and refunds |
| Gson 2.13.1 | Stripe event JSON processing |
| ModelMapper 3.2.2 | Entity-to-DTO mapping |
| Lombok | Reduction of Java boilerplate |
| Spring Scheduling | Hourly price refresh |
| Springdoc OpenAPI 2.8.3 | Interactive API documentation |
| Maven | Dependency management and application builds |
| JUnit 5 / Spring Boot Test | Application context smoke test |
| Docker / Docker Compose | Containerized application and database |
| AWS EC2 / GitHub Actions / Docker Hub | Proposed hosting, automation and image distribution |

## Roles and Authorization

| Role | Responsibilities |
|---|---|
| `GUEST` | Search hotels, manage profile and guests, reserve rooms, pay, view bookings, request supported cancellations, apply to become a host |
| `HOTEL_MANAGER` | Manage owned hotels, rooms, daily inventory, bookings and hotel reports |
| `SUPER_ADMIN` | Review and approve or reject hotel manager applications |

New registrations receive the `GUEST` role. An approved host application adds `HOTEL_MANAGER` to the applicant's existing roles. Super administrator access must be provisioned through a trusted administrative process; public signup does not grant it.

The API uses a stateless Spring Security filter chain. `/admin/**` requires `HOTEL_MANAGER`, `/super-admin/**` requires `SUPER_ADMIN`, and `/host/**`, `/bookings/**` and `/users/**` require authentication. Service-level ownership checks further restrict several hotel, inventory and booking operations. Public browsing and authentication endpoints do not require a JWT.

## Core Business Workflows

### 1. Host onboarding and hotel activation

```mermaid
flowchart LR
    A[Register as Guest] --> B[Submit Host Application]
    B --> C[Pending Review]
    C --> D{Super Admin Decision}
    D -->|Approve| E[Grant HOTEL_MANAGER Role]
    D -->|Reject| F[Rejected Application]
    E --> G[Create Hotel and Rooms]
    G --> H[Activate Hotel]
    H --> I[Initialize Daily Inventory]
    I --> J[Hotel Available for Discovery]
```

Applications record business information and review status. A PostgreSQL partial unique index prevents multiple pending applications for the same user, complementing application-level validation. Activating a hotel initializes its rooms' daily inventory for approximately one year. Adding a room to an already active hotel also initializes inventory.

### 2. Booking lifecycle

```mermaid
stateDiagram-v2
    [*] --> RESERVED: Initialize booking
    RESERVED --> GUESTS_ADDED: Attach guest IDs
    GUESTS_ADDED --> PAYMENTS_PENDING: Create Checkout session
    PAYMENTS_PENDING --> CONFIRMED: Stripe checkout completed
    CONFIRMED --> CANCELLATION_PENDING: Request cancellation
    CANCELLATION_PENDING --> CANCELLATION_PENDING: Refund pending or failed / retry
    CANCELLATION_PENDING --> CANCELLED: Refund succeeds and inventory released
```

The diagram shows the intended normal lifecycle, rather than every transition currently allowed by the implementation. The enum also includes `EXPIRED`.

1. A user selects a hotel, room type, date range and number of rooms.
2. The backend queries and pessimistically locks matching available inventory rows.
3. It validates that all requested dates are available and increments reserved counts inside a transaction.
4. Dynamic prices are calculated across the selected dates and multiplied by the room count.
5. A booking is persisted in the `RESERVED` state.
6. Guest IDs are attached and a Stripe Checkout session is created.
7. A verified Stripe event confirms the booking and updates inventory from reserved to booked.
8. A confirmed booking can enter a refund-backed cancellation workflow.

**Current date convention:** the implementation treats both check-in and check-out as inclusive (`daysBetween + 1`). This is different from conventional hotel-night billing; clients should follow the existing contract until it is deliberately changed.

**Reservation timeout:** guest attachment and payment initiation check a 10-minute age limit. Automatic expiry and inventory reclamation are not implemented by a dedicated scheduler in this snapshot.

### 3. Inventory and concurrency

Each inventory row represents a hotel, room type and date, with total, reserved and booked room counts, a closure flag, daily price and surge factor.

```text
Available rooms = Total rooms - Reserved rooms - Booked rooms
```

Booking initialization uses `PESSIMISTIC_WRITE` locks and transactional updates to reduce race conditions when multiple users reserve the same room type. Confirmation and cancellation also perform locking and inventory updates. The database enforces a unique hotel-room-date combination.

This design is intended to reduce overselling. Full concurrency, expiry, duplicate-webhook and failure-recovery guarantees require additional integration and load testing.

### 4. Dynamic pricing engine

Pricing is implemented using a shared `PricingStrategy` interface and composable decorators. Each decorator delegates to the wrapped strategy and applies its own rule.

```mermaid
flowchart LR
    A[BasePricingStrategy] --> B[SurgePricingStrategy]
    B --> C[OccupancyPricingStrategy]
    C --> D[UrgencyPricingStrategy]
    D --> E[HolidayPricingStrategy]
    E --> F[Final Daily Price]
```

| Pricing rule | Current behavior |
|---|---|
| Base pricing | Uses the room's base price |
| Surge pricing | Multiplies by the inventory's configured surge factor |
| Occupancy pricing | Adds 20% when booked count / total count exceeds 80% |
| Urgency pricing | Adds 15% for inventory dates from today up to, but excluding, today + 7 days |
| Holiday pricing | Adds 25%; currently uses a hardcoded `true` holiday flag as a placeholder |

The adjustments compound multiplicatively. Monetary calculations use `BigDecimal`.

**Example:** for a base price of INR 2,000, a surge factor of 1.10, occupancy above 80%, a date within the urgency window and the current holiday flag:

```text
2,000 × 1.10 × 1.20 × 1.15 × 1.25 = INR 3,795
```

Total booking amount:

```text
Total amount = Sum of dynamic prices for all selected inventory dates × Number of rooms
```

`PricingUpdateService` runs every hour (`0 0 * * * *`), reads hotels in pages of 100, recomputes prices for inventory within the next year, and updates daily minimum hotel prices. The `HotelMinPrice` model supports price-aware hotel discovery without recalculating every strategy at search time.

### 5. Stripe payments and refunds

```mermaid
sequenceDiagram
    participant U as User
    participant B as Booking Backend
    participant D as PostgreSQL
    participant S as Stripe
    U->>B: Initiate payment
    B->>S: Create Checkout session
    S-->>B: Session ID and checkout URL
    B->>D: Store session ID and pending state
    B-->>U: Checkout URL
    U->>S: Complete hosted checkout
    S->>B: Signed checkout.session.completed webhook
    B->>D: Confirm booking and update inventory
    U->>B: Request cancellation
    B->>D: Record cancellation pending and refund attempt
    B->>S: Request refund with idempotency key
    S-->>B: Refund result / subsequent refund webhook
    B->>D: Record result and release inventory if successful
```

The checkout integration creates a Stripe customer and a hosted payment session denominated in INR. The application stores the payment session identifier and verifies incoming webhooks using the `Stripe-Signature` header and configured endpoint signing secret.

The cancellation service separates refund coordination from the transaction that releases inventory. It persists payment intent identifiers, Stripe refund identifiers, refund attempt numbers and refund status. The idempotency key follows the format `booking-refund-{bookingId}-attempt-{attempt}`. Uncertain results reuse the same attempt; a definitively failed refund permits a new attempt. Successful refunds cannot be downgraded by stale results, and final cancellation checks prevent repeated inventory release.

Handled webhook event types:

- `checkout.session.completed`
- `refund.updated`
- `refund.failed`

Refund status values: `NOT_REQUESTED`, `PENDING`, `SUCCEEDED`, `FAILED`.

The current confirmed-booking cancellation path requests a full refund. A configurable cancellation fee or partial-refund policy is not implemented.

## Database Design

```mermaid
erDiagram
    APP_USER ||--o{ USER_ROLES : holds
    APP_USER ||--o{ HOTEL : owns
    APP_USER ||--o{ GUEST : manages
    APP_USER ||--o{ BOOKING : creates
    APP_USER ||--o{ HOTEL_MANAGER_APPLICATION : submits
    APP_USER o|--o{ HOTEL_MANAGER_APPLICATION : reviews
    HOTEL ||--o{ ROOM : contains
    HOTEL ||--o{ INVENTORY : has
    ROOM ||--o{ INVENTORY : tracks
    HOTEL ||--o{ HOTEL_MIN_PRICE : summarizes
    HOTEL ||--o{ BOOKING : receives
    ROOM ||--o{ BOOKING : reserved_as
    BOOKING ||--o{ BOOKING_GUEST : includes
    GUEST ||--o{ BOOKING_GUEST : assigned_to
```

| Table | Purpose |
|---|---|
| `app_user` | User identities and authentication information |
| `user_roles` | User-to-role associations |
| `hotel` | Hotel details, owner and embedded contact information |
| `room` | Room types, base prices, counts and hotel relationship |
| `inventory` | Date-wise capacity and price records |
| `hotel_min_price` | Daily minimum prices per hotel |
| `booking` | Reservations, amounts, lifecycle and Stripe refund/payment references |
| `guest` | User-managed guest details |
| `booking_guest` | Booking-to-guest join table |
| `hotel_manager_application` | Host onboarding requests and review information |

Flyway manages the initial schema through `src/main/resources/db/migration/V1__initial_schema.sql`. Hibernate uses `ddl-auto=validate` rather than automatically updating the schema. Primary and foreign keys, unique user emails, unique payment session/payment intent references, inventory uniqueness and the pending-application partial index are defined in the migration.

## API Reference

**Local base URL:** `http://localhost:8080/api/v1`

**Swagger UI:** [http://localhost:8080/api/v1/swagger-ui/index.html](http://localhost:8080/api/v1/swagger-ui/index.html)

**OpenAPI JSON:** [http://localhost:8080/api/v1/v3/api-docs](http://localhost:8080/api/v1/v3/api-docs)

All paths below are relative to `/api/v1`. Use `Authorization: Bearer <access_token>` on protected endpoints.

### Authentication

| Method | Endpoint | Description |
|---|---|---|
| POST | `/auth/signup` | Create a guest account |
| POST | `/auth/login` | Obtain access token and refresh token cookie |
| POST | `/auth/refresh` | Obtain a new access token using refresh cookie |

### Hotel discovery

| Method | Endpoint | Description |
|---|---|---|
| GET | `/hotels/search` | Search by city, date range and room count |
| GET | `/hotels/{hotelId}/info` | Retrieve hotel and room pricing information |

Both discovery endpoints currently accept JSON request bodies on GET requests. Use Postman or another compatible client; a future API revision should consider query parameters or POST search endpoints for broader browser/proxy compatibility.

### Bookings

| Method | Endpoint | Description |
|---|---|---|
| POST | `/bookings/init` | Reserve available room inventory |
| POST | `/bookings/{bookingId}/addGuests` | Attach a JSON array of guest IDs |
| POST | `/bookings/{bookingId}/payments` | Initialize Stripe Checkout |
| GET | `/bookings/{bookingId}/status` | Retrieve booking state |
| POST | `/bookings/{bookingId}/cancel` | Initiate supported cancellation/refund |

### User profile and guests

| Method | Endpoint | Description |
|---|---|---|
| GET | `/users/profile` | Get current profile |
| PATCH | `/users/profile` | Update profile |
| GET | `/users/myBookings` | Get current user's bookings |
| GET | `/users/guests` | List saved guests |
| POST | `/users/guests` | Add guest |
| PUT | `/users/guests/{guestId}` | Update guest |
| DELETE | `/users/guests/{guestId}` | Delete guest |

### Hotel management (Hotel Manager)

| Method | Endpoint | Description |
|---|---|---|
| POST | `/admin/hotels` | Create hotel |
| GET | `/admin/hotels` | List owned hotels |
| GET | `/admin/hotels/{hotelId}` | Retrieve hotel |
| PUT | `/admin/hotels/{hotelId}` | Update hotel |
| DELETE | `/admin/hotels/{hotelId}` | Delete hotel |
| PATCH | `/admin/hotels/{hotelId}/activate` | Activate hotel and initialize inventory |
| GET | `/admin/hotels/{hotelId}/bookings` | Retrieve hotel bookings |
| GET | `/admin/hotels/{hotelId}/reports` | Get booking count and revenue metrics |

Reports accept optional `startDate` and `endDate` query parameters; defaults are the past month through today. Metrics are based on booking creation timestamps and bookings currently in `CONFIRMED` state.

### Room management (Hotel Manager)

| Method | Endpoint | Description |
|---|---|---|
| POST | `/admin/hotels/{hotelId}/rooms` | Create room type |
| GET | `/admin/hotels/{hotelId}/rooms` | List room types |
| GET | `/admin/hotels/{hotelId}/rooms/{roomId}` | Retrieve room |
| PUT | `/admin/hotels/{hotelId}/rooms/{roomId}` | Update room |
| DELETE | `/admin/hotels/{hotelId}/rooms/{roomId}` | Delete room |

### Inventory management (Hotel Manager)

| Method | Endpoint | Description |
|---|---|---|
| GET | `/admin/inventory/rooms/{roomId}` | List daily inventory |
| PATCH | `/admin/inventory/rooms/{roomId}` | Update date-range closure and surge factor |

### Host applications and super administration

| Method | Endpoint | Access | Description |
|---|---|---|---|
| POST | `/host/apply` | Eligible guest | Submit host application |
| GET | `/host/applications` | Authenticated | View own applications |
| GET | `/super-admin/applications` | Super Admin | List/filter applications by optional status |
| GET | `/super-admin/applications/{applicationId}` | Super Admin | Retrieve application |
| PATCH | `/super-admin/applications/{applicationId}/approve` | Super Admin | Approve and grant manager role |
| PATCH | `/super-admin/applications/{applicationId}/reject` | Super Admin | Reject application |

### Webhooks

| Method | Endpoint | Description |
|---|---|---|
| POST | `/webhook/payment` | Process signed Stripe payment and refund events |

### Example requests

**Signup** (`POST /auth/signup`):

```json
{
  "name": "Demo User",
  "email": "demo@example.com",
  "password": "replace-with-a-strong-password"
}
```

**Login** (`POST /auth/login`):

```json
{
  "email": "demo@example.com",
  "password": "replace-with-a-strong-password"
}
```

**Search** (`GET /hotels/search`, JSON body):

```json
{
  "city": "Kolkata",
  "startDate": "2027-01-10",
  "endDate": "2027-01-12",
  "roomsCount": 1,
  "page": 0,
  "size": 10
}
```

**Initialize booking** (`POST /bookings/init`):

```json
{
  "hotelId": 1,
  "roomId": 1,
  "checkInDate": "2027-01-10",
  "checkOutDate": "2027-01-12",
  "roomsCount": 1
}
```

**Attach guests** (`POST /bookings/1/addGuests`):

```json
[1, 2]
```

Dates and identifiers above are illustrative; use valid, available inventory and guest records in your environment. Hotel discovery depends on generated minimum prices; allow the hourly pricing job to populate them after creating and activating hotels.

Most JSON API responses are wrapped by a global response handler using `timeStamp`, `data` and `error`. Example response structure:

```json
{
  "timeStamp": "2027-01-01T10:00:00",
  "data": {
    "bookingStatus": "CONFIRMED"
  },
  "error": null
}
```

The OpenAPI specification is excluded from this wrapping. Some operations return HTTP 204 with no response body.

## Project Structure

```text
airBnbApp/
├── src/
│   ├── main/
│   │   ├── java/com/Swapnanil/projects/airBnbApp/
│   │   │   ├── advice/          # Global API responses and errors
│   │   │   ├── config/          # CORS, Stripe, Swagger, ModelMapper
│   │   │   ├── controller/      # REST endpoints
│   │   │   ├── dto/             # Requests and responses
│   │   │   ├── entity/          # Domain entities and enums
│   │   │   ├── exception/       # Custom exceptions
│   │   │   ├── repository/      # JPA data access and locking
│   │   │   ├── security/        # Authentication and JWT
│   │   │   ├── service/         # Business logic and scheduling
│   │   │   ├── strategy/        # Dynamic pricing rules
│   │   │   ├── util/            # Shared helpers
│   │   │   └── AirBnbAppApplication.java
│   │   └── resources/
│   │       ├── application.properties  # Environment-backed configuration
│   │       └── db/migration/
│   │           └── V1__initial_schema.sql
│   └── test/                   # Spring Boot context smoke test
├── .mvn/                       # Maven wrapper configuration
├── mvnw
├── mvnw.cmd
├── pom.xml
├── Dockerfile
├── docker-compose.yml
├── .dockerignore
├── .gitignore
└── README.md
```

## Getting Started

### Prerequisites

- Docker Desktop or Docker Engine with the Compose plugin for containerized development.
- Java 21 and the Maven wrapper for non-containerized development.
- PostgreSQL 16 if running without Docker Compose.
- Stripe test-mode API key and webhook signing secret.
- Postman or another API client for testing.

### 1. Clone the repository

```bash
git clone https://github.com/<your-github-username>/airBnbApp.git
cd airBnbApp
```

Replace the placeholder with the actual repository owner. Authenticate if the repository is private.

### 2. Configure the environment

Create a `.env` file in the project root. Use your own values and keep the file out of version control.

```dotenv
DB_NAME=airbnb
DB_USERNAME=airbnb_user
DB_PASSWORD=replace_with_a_strong_database_password
DB_URL=jdbc:postgresql://localhost:5432/airbnb
JWT_SECRET=replace_with_a_random_secret_of_at_least_32_bytes
STRIPE_SECRET_KEY=sk_test_REPLACE_ME
STRIPE_WEBHOOK_SECRET=whsec_REPLACE_ME
FRONTEND_URL=http://localhost:3000
```

| Variable | Purpose |
|---|---|
| `DB_NAME` | Database name used by Docker Compose |
| `DB_USERNAME` | PostgreSQL user |
| `DB_PASSWORD` | PostgreSQL password |
| `DB_URL` | JDBC URL for non-containerized execution; Compose supplies its own internal URL |
| `JWT_SECRET` | Secret used for signing and verifying JWTs |
| `STRIPE_SECRET_KEY` | Stripe server-side API key |
| `STRIPE_WEBHOOK_SECRET` | Stripe endpoint signing secret |
| `FRONTEND_URL` | Base URL for payment success and cancellation redirects |

### 3. Ensure Spring Boot configuration is available

**Important for fresh Git clones and CI/CD:** the inspected `.gitignore` excludes `src/main/resources/application.properties`. The local project contains the file, but a new clone may not. Remove only that exclusion and commit an environment-backed configuration with no embedded credentials. Keep `.env` ignored. If you wish to distribute a sample file, explicitly allow `.env.example` while keeping real environment files excluded.

Create or restore `src/main/resources/application.properties` with the following configuration:

```properties
spring.application.name=airBnbApp
spring.config.import=optional:file:./.env[.properties]

spring.datasource.url=${DB_URL:jdbc:postgresql://localhost:5432/airBnb}
spring.datasource.username=${DB_USERNAME:postgres}
spring.datasource.password=${DB_PASSWORD}

spring.jpa.hibernate.ddl-auto=validate
spring.jpa.show-sql=false
spring.jpa.properties.hibernate.format_sql=true

server.servlet.context-path=/api/v1

jwt.secretKey=${JWT_SECRET}
frontend.url=${FRONTEND_URL:http://localhost:8080}
stripe.secret.key=${STRIPE_SECRET_KEY}
stripe.webhook.secret=${STRIPE_WEBHOOK_SECRET}

spring.flyway.enabled=true
spring.flyway.baseline-on-migrate=true
spring.flyway.baseline-version=1
spring.flyway.locations=classpath:db/migration
```

This mirrors the supplied application's configuration, with SQL logging disabled as a safer deployment default.

### 4. Run with Docker Compose (recommended)

```bash
docker compose up -d --build
docker compose ps
docker compose logs -f app
```

The existing Dockerfile uses a two-stage build:

1. `maven:3.9-eclipse-temurin-21` resolves dependencies and packages the Spring Boot JAR.
2. `eclipse-temurin:21-jre` runs only the packaged application.

The Compose file starts `airbnb-db` using PostgreSQL 16 and `airbnb-backend` using the application image. PostgreSQL has a `pg_isready` health check, and the backend waits for a healthy database before starting. The application is exposed on port 8080; PostgreSQL is not published to the host. The `postgres_data` named volume preserves database data across normal container replacements.

Open Swagger UI after startup:

```text
http://localhost:8080/api/v1/swagger-ui/index.html
```

Useful commands:

```bash
docker compose logs -f postgres   # Database logs
docker compose restart app      # Restart backend
docker compose down             # Stop services, retain named volume
```

Avoid `docker compose down -v` unless intentionally deleting database data.

### 5. Run without Docker (alternative)

Create a PostgreSQL database and set `DB_URL`, username and password in `.env` or your shell. From the project root:

```bash
# Linux / macOS
./mvnw spring-boot:run

# Windows PowerShell
.\mvnw.cmd spring-boot:run
```

Build a runnable JAR:

```bash
./mvnw clean package -DskipTests
java -jar target/airBnbApp-0.0.1-SNAPSHOT.jar
```

For Windows, use `.\mvnw.cmd` instead of `./mvnw`. The existing Docker build skips tests; that is not equivalent to a successful CI test run.

### 6. Test Stripe locally

Use Stripe test mode and the Stripe CLI (separate installation):

```bash
stripe login
stripe listen --events checkout.session.completed,refund.updated,refund.failed --forward-to localhost:8080/api/v1/webhook/payment
```

Set `STRIPE_WEBHOOK_SECRET` to the signing secret printed by the CLI and restart the application with the updated environment. For Docker Compose, recreate the app container using `docker compose up -d --force-recreate app`.

Complete an actual test checkout generated by the application so the session ID corresponds to a persisted booking. A generic synthetic checkout event may not match an existing booking. Verify that payment confirmation updates the booking and inventory, and that a supported cancellation updates refund state and restores inventory only after a successful refund.

## Cloud Deployment & CI/CD

### Deployment status

The project includes Docker and Docker Compose configuration. The intended cloud delivery stack is **GitHub Actions + Docker Hub + AWS EC2**. The following is the deployment design and implementation guide, not a claim that a live endpoint, published registry image, or functioning CI/CD workflow has already been verified. No live URL or passing build badge is asserted until deployment is complete.

### Target infrastructure

```mermaid
flowchart TD
    DEV[Developer / IDE] --> GIT[GitHub Repository]
    GIT --> CI[GitHub Actions CI]
    CI --> TEST[Compile and Test]
    TEST --> BUILD[Build Docker Image]
    BUILD --> REG[Docker Hub Image Registry]
    REG --> CD[Deployment Job]
    CD --> EC2
    CLIENT[API Client] -->|HTTPS| PROXY
    STRIPE[Stripe Webhooks] -->|HTTPS| PROXY
    subgraph EC2[AWS EC2 - Ubuntu Linux]
        PROXY[Nginx Reverse Proxy] --> APP[Spring Boot Container :8080]
        APP --> DB[(PostgreSQL 16 Container)]
        DB --> VOL[(Persistent Docker Volume / EBS)]
    end
    APP --> STRIPE
```

### AWS EC2 setup

1. Provision a suitable Ubuntu EC2 instance and encrypted EBS storage. Choose CPU, memory and storage according to measured application requirements and budget.
2. Configure security groups: SSH (22) restricted to trusted administrative access, HTTPS (443) public, and HTTP (80) as needed for redirects or certificate validation. Do not expose PostgreSQL (5432) publicly.
3. Install Docker Engine and Docker Compose on EC2. Configure permissions and start the Docker service.
4. Prepare a deployment directory containing production Compose configuration and a securely provisioned `.env` file.
5. Configure Nginx as a reverse proxy, a domain/DNS record and a trusted TLS certificate. For this architecture, bind the application port to `127.0.0.1:8080` and forward `/api/v1/` without stripping the prefix.
6. Register the HTTPS Stripe webhook URL: `https://<your-domain>/api/v1/webhook/payment`. Configure the relevant event types and the production endpoint signing secret.
7. Verify database migrations, application startup, authentication, search, checkout and refund behavior in an appropriate test or staging environment before using live payment credentials.

### Production image-based Compose configuration

The existing `docker-compose.yml` builds from local source. For registry-driven continuous deployment, create a separate deployment file such as `compose.prod.yml` (proposed):

```yaml
services:
  postgres:
    image: postgres:16
    environment:
      POSTGRES_DB: ${DB_NAME}
      POSTGRES_USER: ${DB_USERNAME}
      POSTGRES_PASSWORD: ${DB_PASSWORD}
    volumes:
      - postgres_data:/var/lib/postgresql/data
    healthcheck:
      test: ["CMD-SHELL", "pg_isready -U $$POSTGRES_USER -d $$POSTGRES_DB"]
      interval: 5s
      timeout: 5s
      retries: 10
    restart: unless-stopped

  app:
    image: ${APP_IMAGE:?Set APP_IMAGE to a registry image tag}
    ports:
      - "127.0.0.1:8080:8080"
    environment:
      DB_URL: jdbc:postgresql://postgres:5432/${DB_NAME}
      DB_USERNAME: ${DB_USERNAME}
      DB_PASSWORD: ${DB_PASSWORD}
      JWT_SECRET: ${JWT_SECRET}
      STRIPE_SECRET_KEY: ${STRIPE_SECRET_KEY}
      STRIPE_WEBHOOK_SECRET: ${STRIPE_WEBHOOK_SECRET}
      FRONTEND_URL: ${FRONTEND_URL}
    depends_on:
      postgres:
        condition: service_healthy
    restart: unless-stopped

volumes:
  postgres_data:
```

Use a consistent Compose project name and explicitly preserve or migrate the existing database volume when changing deployment configurations. A named volume is not a backup. This single-instance design is suitable as a starting point, not a highly available production cluster.

### Automated pipeline

| Stage | Trigger / Action |
|---|---|
| Continuous integration | Pull request or push: check out code, set up Java 21 and execute Maven tests with a disposable PostgreSQL database and test configuration |
| Image build | After CI succeeds on the deployment branch, build the Docker image |
| Registry publishing | Authenticate to Docker Hub and push an immutable commit-SHA image tag |
| Deployment | Authenticate to EC2 through a restricted, verified deployment channel and pull the new image |
| Container replacement | Recreate only the backend using the new image; preserve the database volume |
| Verification | Poll an application readiness endpoint and perform smoke tests |
| Recovery | If verification fails, redeploy the previous known-good image; handle schema compatibility separately |

Proposed repository workflow path: `.github/workflows/ci-cd.yml`.

Recommended configuration for the deployment job:

| GitHub Actions secret / variable | Purpose |
|---|---|
| `DOCKERHUB_USERNAME` | Registry account |
| `DOCKERHUB_TOKEN` | Scoped registry access token |
| `EC2_HOST` | Deployment hostname |
| `EC2_USER` | Restricted deployment account |
| `EC2_SSH_KEY` | Deployment-only SSH private key, if SSH is used |
| `EC2_KNOWN_HOSTS` | Pre-verified SSH host key for host identity checking |

Alternatively, AWS Systems Manager with appropriate IAM/OIDC permissions can be used instead of inbound SSH from hosted CI runners. Configure the network access model before enabling deployment; do not broadly open SSH solely to make the pipeline work. Keep database, JWT and Stripe runtime secrets on the server or in an appropriate secret manager, rather than embedding them in Docker images or build logs.

A deployment command sequence on EC2 can look like this, once the image is published and the registry and environment are configured:

```bash
export APP_IMAGE=<dockerhub-user>/airbnb-app:<commit-sha>
docker compose -f compose.prod.yml pull app
docker compose -f compose.prod.yml up -d --no-deps app
curl --fail --retry 12 --retry-delay 5 --retry-connrefused \
  http://127.0.0.1:8080/api/v1/v3/api-docs
```

The example assumes PostgreSQL is already running in the same Compose project; bootstrap both services together for the first deployment. Replace placeholders before executing. Persist the selected image tag in the deployment configuration and record the previous tag for rollback. The OpenAPI route is a basic HTTP smoke check, not a database-aware readiness probe; add Spring Boot Actuator or a dedicated health endpoint before relying on automated rollback decisions.

Once the workflow is configured and verified, a developer can release changes by committing and pushing to the configured branch. GitHub Actions performs the remaining build, test, publish and deployment steps automatically.

## Testing and Quality Assurance

The supplied repository contains a basic `@SpringBootTest` application context test. The project's APIs have been manually tested by the developer. Test artifacts and coverage reports were not supplied; automated functional coverage and successful pipeline execution should not be assumed.

Run the current test suite with a reachable test PostgreSQL database and required environment variables:

```bash
./mvnw clean verify
```

Recommended regression and integration tests:

| Area | Test scenario |
|---|---|
| Authentication | Valid signup/login, duplicate emails, invalid and expired JWTs, refresh handling |
| Authorization | Manager versus guest permissions, super admin permissions, cross-user and cross-hotel access attempts |
| Onboarding | Duplicate pending applications, approval, rejection, role changes |
| Booking | Available dates, unavailable dates, invalid input, simultaneous reservations, reservation expiry |
| Pricing | Base price, surge factor, occupancy threshold, urgency boundary, holiday conditions, multi-room totals |
| Payment | Successful checkout, invalid webhook signature, duplicate or out-of-order events, mismatched sessions |
| Refund | Successful, pending and failed refunds, retry idempotency, stale events and inventory restoration |
| Persistence | Fresh Flyway migration, schema validation, container restart and data persistence |
| Deployment | Clean clone build, image publishing, readiness verification, rollback and restore procedures |

## Engineering Highlights

| Concept | Application in the project |
|---|---|
| Abstraction | Service and pricing interfaces define business contracts |
| Encapsulation | Business rules reside in services and pricing implementations rather than controllers |
| Composition | Pricing decorators wrap other `PricingStrategy` objects |
| Polymorphism | Different pricing implementations are accessed through a common interface |
| Strategy pattern | Each pricing algorithm follows the same calculation contract |
| Decorator pattern | Pricing rules are stacked without changing the base pricing implementation |
| Dependency injection | Spring manages controllers, services and repositories; constructor injection is used extensively |
| Repository pattern | Persistence logic is separated from business logic |
| DTO pattern | Transport contracts are separated from persistent entities |
| Transaction management | Multi-step inventory and booking updates use transactional boundaries |
| Pessimistic locking | Database locks protect selected inventory and cancellation updates |
| Event-driven integration | Stripe webhooks drive payment and refund state updates |
| Idempotent refund requests | Per-attempt Stripe idempotency keys reduce duplicate refund requests |
| Pagination and scheduling | Hotels are processed in bounded pages during periodic pricing updates |
| Schema-as-code | Flyway migrations define a reproducible database schema |
| Containerization | Multi-stage builds and Compose provide a repeatable runtime environment |

## Security and Production Hardening

Implemented foundations include BCrypt password hashing, signed JWTs, a stateless security filter chain, role-based route restrictions, ownership checks in business services, environment-backed secrets and signed Stripe webhook verification. The access token lifetime is 10 minutes; the current refresh token lifetime is 180 days, and login sets an HTTP-only refresh cookie.

Before public production exposure:

- Rotate any real credentials that have been shared or accidentally committed. Never commit `.env`, private keys or live Stripe credentials.
- Distinguish access and refresh token types, implement refresh rotation/revocation as needed, shorten refresh lifetime where appropriate, and set explicit Secure/SameSite cookie policies over HTTPS. Review CSRF protections for cookie-dependent endpoints.
- Externalize the allowed CORS origin and permit required methods such as PATCH; the current CORS configuration is hardcoded for `http://localhost:3000` and does not include PATCH. Verify preflight handling with Spring Security.
- Audit ownership checks for every identifier-based operation, including guest IDs attached to bookings and room/hotel consistency.
- Add validation for dates, positive room counts and permitted booking transitions. Implement automated release of expired reservations and reconcile checkout completion arriving after expiry.
- Harden webhook event deduplication and atomic payment confirmation. Refund idempotency does not by itself guarantee checkout idempotency.
- Replace the placeholder holiday rule with real holiday data and guard against zero inventory capacity in occupancy calculations.
- Protect or disable public Swagger access where appropriate; add rate limiting, structured logging, health probes and monitoring.
- Schedule encrypted PostgreSQL backups, test restore procedures and evaluate a managed PostgreSQL service such as Amazon RDS for stronger operational resilience.

## Roadmap

- [x] Spring Boot REST API and relational domain model
- [x] JWT authentication and role-based access control
- [x] Hotel, room and inventory management
- [x] Host applications and super admin review
- [x] Dynamic pricing strategy and scheduled price updates
- [x] Booking, Stripe Checkout, cancellation and refund logic
- [x] Hotel reports and Swagger documentation
- [x] Flyway migration and Docker/Compose configuration
- [ ] Verify clean GitHub clone builds with tracked environment-backed configuration
- [ ] Expand automated unit, integration and concurrency tests
- [ ] Implement and verify GitHub Actions CI/CD, Docker Hub publishing and AWS EC2 deployment
- [ ] Add production domain, TLS, monitoring, health checks and automated backups
- [ ] Complete security hardening, reservation expiry recovery and payment-event reconciliation
- [ ] Integrate a frontend and real holiday calendar data

## Contributing

Create a feature branch, make focused changes, add or update relevant tests, and submit a pull request. Include a Flyway migration for schema changes rather than editing an already-applied migration. Keep credentials and generated build artifacts out of commits.

```bash
git checkout -b feature/your-feature
git add <changed-files>
git commit -m "feat: describe the change"
git push -u origin feature/your-feature
```

## License & Disclaimer

No explicit license file was present in the supplied project snapshot. The repository owner may add a license when ready to define reuse and distribution terms.

This is an independent educational and portfolio project inspired by hotel-booking platforms. It is not affiliated with or endorsed by Airbnb. Stripe test credentials should be used for development and demonstration until the application has been reviewed for live payment use.

---

<div align="center">

**Built with Java, Spring Boot and PostgreSQL. Designed around real-world booking workflows, extensible business logic and automated cloud delivery.**

</div>

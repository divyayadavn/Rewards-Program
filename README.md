# Retailer Rewards Program

A Spring Boot RESTful API that calculates reward points earned by customers based on their purchase transactions over a rolling three-month window.


## Business Rules

|Purchase Amount|Points Earned|
|-|-|
|Below $50|0 points|
|Between $50 and $100|1 point per whole dollar|
|Above $100|2 points per whole dollar above $100, plus 50 for the $50–$100 tier|

**Example:** A $120 purchase earns `2 × $20 + 1 × $50 = 90 points`

Only whole-dollar values are counted — fractional cents are truncated, following standard retail rewards practice.

\---

## Tech Stack

|Layer|Technology|
|-|-|
|Framework|Spring Boot 3.2|
|Language|Java 17|
|Database|H2 In-Memory (auto-configured, no setup required)|
|ORM|Spring Data JPA / Hibernate 6|
|Boilerplate|Lombok|
|Validation|Jakarta Bean Validation|
|Testing|JUnit 5, Mockito, MockMvc, TestRestTemplate|
|Build|Maven 3.8+|

\---

## Architecture

The application follows a standard **layered (n-tier) architecture** where each layer has a single responsibility and communicates only with the layer directly below it.

```
┌──────────────────────────────────────────────────────────┐
│                        CLIENT                            │
│              (Browser / Postman / REST client)           │
└─────────────────────────┬────────────────────────────────┘
                          │ HTTP Request
                          ▼
┌──────────────────────────────────────────────────────────┐
│                   CONTROLLER LAYER                       │
│   RewardsController · WelcomeController                  │
│   - Receives and validates HTTP requests                 │
│   - Delegates all logic to the Service layer             │
│   - Returns ResponseEntity with JSON                     │
└─────────────────────────┬────────────────────────────────┘
                          │ Method call
                          ▼
┌──────────────────────────────────────────────────────────┐
│                    SERVICE LAYER                         │
│   RewardsService (interface)                             │
│   RewardsServiceImpl (implementation)                    │
│   - Owns all business logic                              │
│   - Computes the 3-month date window dynamically         │
│   - Applies the tiered points formula                    │
│   - Aggregates points per customer per month             │
└─────────────────────────┬────────────────────────────────┘
                          │ JPA calls
                          ▼
┌──────────────────────────────────────────────────────────┐
│                  REPOSITORY LAYER                        │
│   TransactionRepository (Spring Data JPA)                │
│   - CRUD + custom query methods                          │
│   - Filters transactions by customer and date range      │
└─────────────────────────┬────────────────────────────────┘
                          │ SQL
                          ▼
┌──────────────────────────────────────────────────────────┐
│                    DATABASE LAYER                        │
│   H2 In-Memory Database                                  │
│   - transactions table (auto-created by Hibernate)       │
│   - Seeded with sample data by DataInitializer           │
└──────────────────────────────────────────────────────────┘
```

### Cross-cutting concerns

```
GlobalExceptionHandler  ──▶  catches exceptions from any layer and maps
                              them to structured ErrorResponse JSON

DataInitializer         ──▶  CommandLineRunner that seeds the H2 database
                              on startup; disabled during tests
```

## Project Structure

```
rewards-program/
├── src/
│   ├── main/
│   │   ├── java/com/retailer/rewards/
│   │   │   ├── RewardsProgramApplication.java   # Application entry point
│   │   │   ├── config/
│   │   │   │   └── DataInitializer.java         # Seeds sample data on startup
│   │   │   ├── controller/
│   │   │   │   ├── RewardsController.java       # Rewards REST endpoints
│   │   │ 
│   │   │   ├── dto/
│   │   │   │   ├── ErrorResponse.java           # Error payload DTO
│   │   │   │   └── RewardsSummary.java          # Rewards summary DTO
│   │   │   ├── exception/
│   │   │   │   ├── CustomerNotFoundException.java
│   │   │   │   └── GlobalExceptionHandler.java  # Centralised error handling
│   │   │   ├── model/
│   │   │   │   └── Transaction.java             # JPA entity
│   │   │   ├── repository/
│   │   │   │   └── TransactionRepository.java   # Spring Data JPA repository
│   │   │   └── service/
│   │   │       ├── RewardsService.java          # Service interface
│   │   │       └── RewardsServiceImpl.java      # Business logic implementation
│   │   └── resources/
│   │       └── application.properties
│   └── test/
│       ├── java/com/retailer/rewards/
│       │   ├── controller/
│       │   │   └── RewardsControllerTest.java   # MockMvc web layer tests
│       │   ├── service/
│       │   │   └── RewardsServiceTest.java      # Unit tests (mocked repo)
│       │   └── integration/
│       │       └── RewardsIntegrationTest.java  # Full-stack integration tests
│       └── resources/
│           └── application-test.properties
├── .gitignore
├── pom.xml
└── README.md
```

\---

## Package Details

### `com.retailer.rewards`

Root package. Contains only `RewardsProgramApplication.java` — the `@SpringBootApplication` entry point that bootstraps the Spring context and starts the embedded Tomcat server on port 8080.

\---

### `com.retailer.rewards.controller`

Handles all inbound HTTP requests. Controllers are intentionally thin — no business logic lives here. They extract path/query parameters, delegate to the service layer, and wrap results in `ResponseEntity`.

|Class|Purpose|
|-|-|
|`RewardsController`|Exposes `GET /api/rewards`, `GET /api/rewards/{customerId}`, and `GET /api/rewards/calculate`
\---

### `com.retailer.rewards.service`

The heart of the application — all business logic lives here. Coded to the `RewardsService` interface so the implementation can be swapped or mocked in tests without changing the controller.

|Class|Purpose|
|-|-|
|`RewardsService`|Interface defining the public service contract|
|`RewardsServiceImpl`|Computes the 3-month date window, applies the tiered rewards formula, and aggregates per-customer per-month results|

\---

### `com.retailer.rewards.repository`

Spring Data JPA repository layer. Extends `JpaRepository` for standard CRUD, plus custom derived query methods for date-range and customer-existence checks. No SQL is written manually.

|Class|Purpose|
|-|-|
|`TransactionRepository`|Queries the `transactions` table by customer ID, date range, or both|

\---

### `com.retailer.rewards.model`

JPA entity classes that map directly to database tables. Annotated with `@Entity`, `@Table`, and field-level constraints.

|Class|Purpose|
|-|-|
|`Transaction`|Maps to `transactions` table; holds `customerId`, `customerName`, `transactionDate`, and `amount`|

\---

### `com.retailer.rewards.dto`

Data Transfer Objects used as API response payloads. Kept separate from entity classes so that database schema changes do not break the API contract, and so that only the fields the client needs are exposed.

|Class|Purpose|
|-|-|
|`RewardsSummary`|API response object: customer ID, name, per-month points map (`YYYY-MMMM → points`), and grand total|
|`ErrorResponse`|Uniform error envelope returned for all exceptions: HTTP status, message, and timestamp|

\---

### `com.retailer.rewards.exception`

Centralises all exception handling so no controller ever needs a `try/catch` block.

|Class|Purpose|
|-|-|
|`CustomerNotFoundException`|Thrown by the service when a requested customer ID has no records in the database|
|`GlobalExceptionHandler`|`@RestControllerAdvice` that intercepts every exception and maps it to the correct HTTP status code and `ErrorResponse` body|

\---

### `com.retailer.rewards.config`

Spring configuration and startup components.

|Class|Purpose|
|-|-|
|`DataInitializer`|`CommandLineRunner` that seeds 5 customers / 30+ transactions into H2 on startup; annotated `@Profile("!test")` so it is skipped during integration tests|

\---


### Data Persistence

Transactions are stored in an **H2 in-memory database** that is automatically created and dropped with the application lifecycle. Hibernate auto-generates the DDL from the `@Entity` annotations.

```
transactions table
────────────────────────────────────
id                BIGINT  (auto PK)
customer\\\_id       VARCHAR NOT NULL
customer\\\_name     VARCHAR NOT NULL
transaction\\\_date  DATE    NOT NULL
amount            DECIMAL(10,2) NOT NULL
```

`DataInitializer` seeds realistic data on startup so every endpoint is immediately usable with no manual SQL required.

\---

### Error Handling Strategy

All exceptions bubble up to `GlobalExceptionHandler` (`@RestControllerAdvice`):

|Exception|HTTP Status|When it occurs|
|-|-|-|
|`CustomerNotFoundException`|404|Customer ID not found in the database|
|`IllegalArgumentException`|400|Negative amount, null or blank customer ID|
|`MethodArgumentNotValidException`|400|Bean Validation failure on a request field|
|`MethodArgumentTypeMismatchException`|400|Non-numeric value for a numeric parameter|
|`NoResourceFoundException`|404|Browser auto-requests (`/favicon.ico`, etc.)|
|`Exception` (catch-all)|500|Any unhandled server-side error|

Every error — regardless of type — returns the same JSON envelope:

```json
{
  "status": 404,
  "message": "No transactions found for customer ID: XYZ",
  "timestamp": "2026-03-15T10:30:00.123"
}
```

\---

### Test Strategy

|Layer|Tool|What is tested|
|-|-|-|
|Service unit|JUnit 5 + Mockito|Points formula, all boundary values, negative inputs, null/blank customer ID, multi-month aggregation, unknown customer — no Spring context loaded|
|Controller web|MockMvc (`@WebMvcTest`)|HTTP status codes, JSON response shape, missing/invalid parameters — service is fully mocked|
|Integration|`@SpringBootTest` + `TestRestTemplate`|Full HTTP request → embedded server → real H2 database → JSON response; verifies correct totals and dynamic month key format end-to-end|

\---

## Getting Started

### Prerequisites

* Java 17+
* Maven 3.8+

### Build and Run

```bash
# Clone the repository
git clone https://github.com/divyayadavn/Rewards-Program.git
cd rewards-program

# Build and run all tests
mvn clean install

# Start the application
mvn spring-boot:run
```

The API starts on **http://localhost:8080**.

The H2 console is available at **http://localhost:8080/h2-console**  
JDBC URL: `jdbc:h2:mem:rewardsdb` | User: `sa` | Password: *(empty)*

\---

## API Endpoints

### `GET /`

Returns a JSON directory of all available endpoints so you know the app is running.

\---

### `GET /api/rewards`

Returns reward summaries for **all customers** over the last 3 calendar months.

**Response (200):**

```json
\\\[
  {
    "customerId": "CUST001",
    "customerName": "TestUser1",
    "monthlyPoints": {
      "2026-MARCH": 340,
      "2026-APRIL": 111,
      "2026-MAY":   90
    },
    "totalPoints": 541
  }
]
```

\---

### `GET /api/rewards/{customerId}`

Returns the reward summary for a **single customer**.

|Parameter|Type|Description|
|-|-|-|
|`customerId`|String|Customer unique identifier|

**Success (200):**

```json
{
  "customerId": "CUST001",
  "customerName": "TestUser1",
  "monthlyPoints": {
    "2026-MARCH": 90
  },
  "totalPoints": 90
}
```

**Not Found (404):**

```json
{
  "status": 404,
  "message": "No transactions found for customer ID: XYZ",
  "timestamp": "2026-03-15T10:30:00.000"
}
```

\---

### `GET /api/rewards/calculate?amount={amount}`

Calculates reward points for a **given dollar amount** with no database lookup — useful for client-side previews.

|Parameter|Type|Description|
|-|-|-|
|`amount`|double|Purchase amount in dollars (≥ 0)|

**Success (200):** Returns a single integer representing the points earned.

**Bad Request (400):** Returned for negative values or non-numeric input.

## Running Tests

```bash
# All tests
mvn test

# Unit tests only
mvn test -Dtest=RewardsServiceTest

# Controller (web layer) tests only
mvn test -Dtest=RewardsControllerTest

# Integration tests only
mvn test -Dtest=RewardsIntegrationTest
```




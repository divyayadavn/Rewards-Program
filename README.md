# Retailer Rewards Program

A Spring Boot RESTful API that calculates reward points earned by customers based on their purchase transactions over a rolling three-month window.


## Business Rules

| Purchase Amount      | Points Earned                        |
|----------------------|--------------------------------------|
| Below $50            | 0 points                             |
| Between $50 and $100 | 1 point per dollar                   |
| Above $100           | 2 points per dollar (above $100) + 50 points for the $50–$100 tier |

**Example:** A $120 purchase earns `2 × $20 + 1 × $50 = 90 points`

Only whole-dollar values are counted (fractional cents are truncated, following standard retail rewards practice).

---

```

---

## Getting Started

### Prerequisites

- Java 17+
- Maven 3.8+


```b

# Build
mvn clean install

# Run
mvn spring-boot:run
```

The API starts on **http://localhost:8080**.


---

## API Endpoints

### `GET /api/rewards`
Returns reward summaries for **all customers** over the last 3 calendar months.

**Response:**
```json
[
  {
    "customerId": "CUST001",
    "customerName": "TestUser1",
    "monthlyPoints": {
      "2024-MARCH": 365,
      "2024-APRIL": 111
    },
    "totalPoints": 476
  }
]
```

---

### `GET /api/rewards/{customerId}`
Returns reward summary for a **single customer**.

| Parameter    | Type   | Description              |
|--------------|--------|--------------------------|
| `customerId` | String | Customer unique identifier |

**Success (200):**
```json
{
  "customerId": "CUST001",
  "customerName": "TestUser1",
  "monthlyPoints": {
    "2024-MARCH": 90
  },
  "totalPoints": 90
}
```

**Not Found (404):**
```json
{
  "status": 404,
  "message": "No transactions found for customer ID: XYZ",
  "timestamp": "2026-05-07 T10:30:00"
}
```

---

### `GET /api/rewards/calculate?amount={amount}`
Calculates reward points for a **given dollar amount** without a database lookup.

| Parameter | Type   | Description                     |
|-----------|--------|---------------------------------|
| `amount`  | double | Purchase amount in dollars (≥ 0) |

**Success (200):** Returns a single integer (the points earned).

**Error (400):** Returned for negative amounts or non-numeric input.

---
---
```



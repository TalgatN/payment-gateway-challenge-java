# Payment Gateway Challenge

This project implements a simple payment gateway API for processing card payments and retrieving previously processed payment details.

The gateway validates incoming payment requests, calls the provided acquiring bank simulator for valid requests, stores successful payment attempts in memory, and exposes an endpoint to retrieve payment details by id.

## Tech stack

- Java
- Spring Boot
- Gradle
- Bean Validation
- In-memory repository
- Docker Compose for the acquiring bank simulator

## Running the application

### 1. Start the acquiring bank simulator

From the project root, run:

```bash
docker-compose up
```

The bank simulator runs on:

```text
http://localhost:8080
```

### 2. Start the payment gateway

In a separate terminal, run:

```bash
./gradlew bootRun
```

The payment gateway runs on:

```text
http://localhost:8090
```

### 3. Swagger UI

Swagger UI is available at:

```text
http://localhost:8090/swagger-ui/index.html
```

## API endpoints

### Process a payment

```http
POST /payments
```

Example request:

```json
{
  "card_number": "2222405343248877",
  "expiry_month": 12,
  "expiry_year": 2030,
  "currency": "GBP",
  "amount": 100,
  "cvv": "123"
}
```

Example successful response:

```json
{
  "id": "b1b1d6d2-77d5-4d4b-9d63-2a89328d5d72",
  "status": "Authorized",
  "card_number_last_four": "8877",
  "expiry_month": 12,
  "expiry_year": 2030,
  "currency": "GBP",
  "amount": 100
}
```

The payment status can be:

- `Authorized`
- `Declined`

Invalid requests are rejected before the acquiring bank is called.

Example rejected response:

```json
{
  "status": "Rejected",
  "message": "Card number must be 14-19 numeric digits; Amount must be a positive integer in minor currency units",
  "errors": [
    "Card number must be 14-19 numeric digits",
    "Amount must be a positive integer in minor currency units"
  ]
}
```

### Retrieve a payment

```http
GET /payments/{id}
```

Example response:

```json
{
  "id": "b1b1d6d2-77d5-4d4b-9d63-2a89328d5d72",
  "status": "Authorized",
  "card_number_last_four": "8877",
  "expiry_month": 12,
  "expiry_year": 2030,
  "currency": "GBP",
  "amount": 100
}
```

If the payment does not exist, the API returns HTTP 404.

## Validation rules

The payment gateway validates the following fields before calling the acquiring bank:

| Field | Rule |
|---|---|
| `card_number` | Required, numeric, 14-19 digits |
| `expiry_month` | Required, between 1 and 12 |
| `expiry_year` | Required, positive, and together with expiry month must be in the future |
| `currency` | Required, exactly 3 letters, limited to GBP, USD and EUR |
| `amount` | Required, positive integer in minor currency units |
| `cvv` | Required, numeric, 3-4 digits |

## Running tests

To run the automated tests:

```bash
./gradlew test
```

## Design considerations and assumptions

The implementation focuses on the core payment gateway requirements without adding unnecessary infrastructure. I kept the design simple and separated the main responsibilities between the controller, service, bank client, validation, and in-memory repository.

Payment requests are validated before the acquiring bank is called. If a request is invalid, the gateway returns a `Rejected` response with HTTP 400 and does not call the bank or store a payment. This follows the requirement that no payment is created when invalid information is supplied.

For valid requests, the gateway calls the acquiring bank simulator and maps the response to either `Authorized` or `Declined`. Only these successfully processed payment attempts are stored.

If the acquiring bank is unavailable, the gateway returns HTTP 502 Bad Gateway. I did not treat this as `Rejected`, because the merchant request may be valid and the acquiring bank has already been called.

Payments are stored in an in-memory repository, as allowed by the requirements. The repository currently stores the payment response representation directly because it matches the fields required by the API. In a production system, I would introduce a dedicated `Payment` domain/entity model and map it to separate API response DTOs.

The API never returns the full card number or CVV. Only the last four card digits are exposed, and they are stored as a string to preserve values such as `0007`.

The gateway supports three currencies: `GBP`, `USD`, and `EUR`. Currency input is accepted case-insensitively and normalised to uppercase in responses.

Separate DTOs are used for processing and retrieval responses so the endpoint contracts can evolve independently in the future.

## Acquiring bank simulator behaviour

The provided bank simulator responds based on the submitted card number:

| Card number ending | Bank response |
|---|---|
| Odd digit: 1, 3, 5, 7, 9 | Authorized |
| Even digit: 2, 4, 6, 8 | Declined |
| 0 | Service unavailable |

## Future improvements

Given more time, I would consider adding:

- a dedicated `Payment` domain model instead of storing response DTOs directly
- persistent storage
- idempotency support to protect against duplicate payment submissions
- retry and timeout handling for the acquiring bank integration
- structured logging and monitoring
- more detailed error responses
- integration tests against the bank simulator

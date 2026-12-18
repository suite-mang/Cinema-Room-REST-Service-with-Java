# Cinema Room REST Service

A Spring Boot REST service for a small movie theatre: it shows available seats, sells tickets, refunds them, and reports sales statistics to managers.

Built as the [Hyperskill project #189](https://hyperskill.org/projects/189) (all 4 stages).

## Features

- 9 × 9 cinema room (81 seats)
- Ticket pricing: rows 1–4 cost **$10**, rows 5–9 cost **$8**
- Purchase a seat and receive a unique UUID token
- Return a ticket with its token
- Password-protected statistics: income, available seats, purchased tickets

## Tech stack

- Java 17+ (uses `record`)
- Spring Boot (Web)
- Gradle

## Running

The application code is in `Cinema Room REST Service with Java/task/src/cinema/Main.java`.

From IntelliJ IDEA: open the project and run `Main`.

From the command line:

```bash
./gradlew :Cinema_Room_REST_Service_with_Java-task:bootRun
```

The server starts on **http://localhost:28852** (configured in `src/resources/application.properties`).

> All data is kept in memory. Restarting the app resets every seat and token.

## API

| Method | Endpoint | Description |
|---|---|---|
| GET | `/seats` | List the room size and all available seats |
| POST | `/purchase` | Buy a ticket for a seat |
| POST | `/return` | Refund a ticket by token |
| GET | `/stats?password=super_secret` | Show theatre statistics |

### `GET /seats`

```json
{
  "rows": 9,
  "columns": 9,
  "seats": [
    { "row": 1, "column": 1, "price": 10 },
    { "row": 1, "column": 2, "price": 10 }
  ]
}
```

### `POST /purchase`

Request:
```json
{ "row": 3, "column": 4 }
```

Response `200 OK`:
```json
{
  "token": "e739267a-7031-4123-b1e4-6b9a7c0d4f11",
  "ticket": { "row": 3, "column": 4, "price": 10 }
}
```

Errors (`400 Bad Request`):
```json
{ "error": "The ticket has been already purchased!" }
```
```json
{ "error": "The number of a row or a column is out of bounds!" }
```

### `POST /return`

Request:
```json
{ "token": "e739267a-7031-4123-b1e4-6b9a7c0d4f11" }
```

Response `200 OK`:
```json
{ "ticket": { "row": 3, "column": 4, "price": 10 } }
```

Error (`400 Bad Request`):
```json
{ "error": "Wrong token!" }
```

### `GET /stats?password=super_secret`

Response `200 OK`:
```json
{ "income": 30, "available": 78, "purchased": 3 }
```

Missing or wrong password (`401 Unauthorized`):
```json
{ "error": "The password is wrong!" }
```

## Testing with Postman

1. Start the app.
2. `GET http://localhost:28852/seats`: you should see 81 seats.
3. `POST http://localhost:28852/purchase` with **Body → raw → JSON** `{ "row": 3, "column": 4 }`. Copy the `token` from the response.
4. `GET http://localhost:28852/stats?password=super_secret`: `income` 10, `available` 80, `purchased` 1.
5. `POST http://localhost:28852/return` with `{ "token": "<your token>" }`.
6. Check `/stats` again: it should be back to `income` 0, `available` 81, `purchased` 0.

If a POST returns `415 Unsupported Media Type`, set the body type to **JSON** instead of Text.

### Examples with curl

```bash
curl http://localhost:28852/seats
curl -X POST http://localhost:28852/purchase -H "Content-Type: application/json" -d '{"row":3,"column":4}'
curl -X POST http://localhost:28852/return -H "Content-Type: application/json" -d '{"token":"<your token>"}'
curl "http://localhost:28852/stats?password=super_secret"
```

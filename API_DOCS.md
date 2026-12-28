# SettleCart — API Documentation

- **Base URL (local):** `http://localhost:8080`
- **Interactive Swagger UI:** `http://localhost:8080/swagger-ui.html`
- **OpenAPI JSON Spec:** `http://localhost:8080/v3/api-docs`

---

## Common Headers

| Header | Required | Purpose |
|---|---|---|
| `Content-Type` | For `POST`/`PUT` | `application/json` |
| `Authorization` | Protected routes | `Bearer <accessToken>` *(must be an **access** token, never a refresh token)* |
| `X-Request-Id` | Optional | Custom trace ID (`<= 64` chars). Reused if provided; otherwise generated as a UUID and echoed in the response header and server logs. |

---

## Endpoint Summary

| Method | Endpoint | Auth / Role | Status |
|---|---|---|---|
| `GET` | `/api/health` | Public | Live |
| `POST` | `/api/auth/register` | Public | Live |
| `POST` | `/api/auth/login` | Public | Live |
| `POST` | `/api/auth/refresh` | Public | Live |
| `GET` | `/api/users/me` | Authenticated | Live |
| `GET` | `/actuator/health` | Public | Live |
| `GET` | `/actuator/info` | Public | Live |
| `GET` | `/actuator/loggers/{logger}` | `ROLE_ADMIN` | Live |
| `POST` | `/actuator/loggers/{logger}` | `ROLE_ADMIN` | Live |

---

## 1. Health

### `GET /api/health`
Checks whether the SettleCart API is alive.

- **Auth:** Public
- **Response (`200 OK`):**
```json
{
  "status": "UP",
  "service": "SettleCart",
  "timestamp": "2026-12-27T04:20:00.123456Z"
}
```

---

## 2. Auth

### `POST /api/auth/register`
Registers a new user and creates their INR wallet atomically inside the same PostgreSQL transaction.

- **Auth:** Public
- **Validation Rules:**
  - `fullName`: required, 2–100 chars
  - `email`: required, valid email, max 150 chars, unique (stored lowercase)
  - `password`: required, 8–72 chars (BCrypt limit)
  - `role`: optional (`CUSTOMER` or `VENDOR`). Defaults to `CUSTOMER`. **`ADMIN` self-registration is rejected.**
- **Request Body:**
```json
{
  "fullName": "Akash Ghosh",
  "email": "akash@settlecart.com",
  "password": "Password123",
  "role": "CUSTOMER"
}
```
- **Response (`201 Created`):**
```json
{
  "accessToken": "<jwt-access-token>",
  "refreshToken": "<jwt-refresh-token>",
  "tokenType": "Bearer",
  "expiresInSeconds": 900,
  "user": {
    "id": "550e8400-e29b-41d4-a716-446655440000",
    "userCode": "CUS-A7F39C12",
    "fullName": "Akash Ghosh",
    "email": "akash@settlecart.com",
    "role": "CUSTOMER",
    "createdAt": "2026-12-27T04:20:00.123456Z"
  }
}
```
- **Common Errors (`400 Bad Request`):**
  - Validation errors (`fieldErrors` populated)
  - `"Cannot self-register with privileged role"` (`ADMIN` and `SUPER_ADMIN` blocked)
  - `"Email is already registered"`

---

### `POST /api/auth/login`
Authenticates an existing user and issues a fresh access + refresh token pair.

- **Auth:** Public
- **Request Body:**
```json
{
  "email": "akash@settlecart.com",
  "password": "Password123"
}
```
- **Response (`200 OK`):** Same `AuthResponse` JSON as `/api/auth/register`.
- **Common Errors (`400 Bad Request`):**
  - `"Invalid email or password"` *(intentionally identical for wrong email or wrong password)*
  - `"Account is disabled"`

---

### `POST /api/auth/refresh`
Exchanges a valid **refresh** token for a brand-new access + refresh token pair.

- **Auth:** Public (requires valid `refreshToken` in body)
- **Request Body:**
```json
{
  "refreshToken": "<jwt-refresh-token>"
}
```
- **Response (`200 OK`):** Same `AuthResponse` JSON as `/api/auth/register`.
- **Common Errors (`400 Bad Request`):**
  - `"Invalid or expired refresh token"`
  - `"Token is not a refresh token"` *(when an access token is sent here)*
  - `"Account is disabled"`

---

## 3. Users

### `GET /api/users/me`
Returns the profile of the currently authenticated user.

- **Auth:** Required (`Authorization: Bearer <accessToken>`)
- **Response (`200 OK`):** `UserResponse` JSON (never exposes `passwordHash`)
- **Unauthenticated / Invalid / Refresh token:** `403 Forbidden`

---

## 4. Actuator & Operations

### `GET /actuator/health`
Shows health of the API and all 4 connected data stores (`db`, `mongo`, `redis`, `elasticsearch`).

- **Auth:** Public *(local dev currently has `show-details: always`; restrict in production)*

### `GET /actuator/info`
Returns basic application info.

- **Auth:** Public

### `GET /actuator/loggers/{logger}` & `POST /actuator/loggers/{logger}`
Inspects or dynamically changes log levels **without restarting the app**.

- **Auth:** `ROLE_ADMIN` required
- **Example `POST /actuator/loggers/com.java.settlecart`:**
```json
{
  "configuredLevel": "DEBUG"
}
```

---

## Standard Error Format (`ApiErrorResponse`)

All handled errors return this consistent JSON shape (never stack traces or SQL details):

```json
{
  "timestamp": "2026-12-27T04:20:00.123456Z",
  "status": 400,
  "error": "Bad Request",
  "message": "Validation failed",
  "path": "/api/auth/register",
  "requestId": "demo-123",
  "fieldErrors": {
    "email": "Must be a valid email address"
  }
}
```

> **Tip:** Quote the `requestId` to locate the exact matching log line (`[SettleCart,<requestId>]`) on the server.

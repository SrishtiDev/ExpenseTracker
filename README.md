# ExpenseTracker API

A production-ready REST API for tracking personal expenses, built with Java 17, Spring Boot 3.x, and PostgreSQL.

## Tech Stack

- **Java 17** + **Spring Boot 3.2.5**
- **PostgreSQL 16** (via Spring Data JPA / Hibernate)
- **Maven** for build management
- **Docker + Docker Compose** for local setup
- **JWT Authentication** (jjwt 0.12.5)
- **JUnit 5 + Mockito** for unit testing

## Features

- 🔐 **Authentication** — Register & Login with JWT tokens
- 👤 **User Isolation** — Each user's data is fully isolated
- 📁 **Categories** — CRUD for expense categories (e.g., Food, Travel, Rent)
- 💸 **Transactions** — CRUD for expenses with filtering by date range and category
- 📊 **Monthly Summary** — Total spending per category for a given month/year
- 📄 **Pagination** — All list endpoints support `page` and `size` query params

## Quick Start with Docker

```bash
# Clone the repository
git clone <repo-url>
cd ExpenseTracker

# Start the application
docker compose up --build

# The API will be available at http://localhost:8080
```

To stop:
```bash
docker compose down

# To also remove the database volume:
docker compose down -v
```

## Running Locally (without Docker)

1. Ensure PostgreSQL is running locally with a database named `expense_tracker`
2. Update `src/main/resources/application.properties` or set environment variables:
   ```
   DB_URL=jdbc:postgresql://localhost:5433/expense_tracker
   DB_USERNAME=postgres
   DB_PASSWORD=postgres
   ```
3. Run:
   ```bash
   mvn spring-boot:run
   ```

## Running Tests

```bash
mvn test
```

---

## API Endpoints

### Authentication (No auth required)

| Method | Path                  | Description        |
|--------|-----------------------|--------------------|
| POST   | `/api/auth/register`  | Register new user  |
| POST   | `/api/auth/login`     | Login & get token  |

#### POST `/api/auth/register`

**Request:**
```json
{
  "firstName": "John",
  "lastName": "Doe",
  "email": "john@example.com",
  "password": "password123"
}
```

**Response (201 Created):**
```json
{
  "token": "eyJhbGciOiJIUzM4NCJ9...",
  "email": "john@example.com",
  "firstName": "John",
  "lastName": "Doe"
}
```

#### POST `/api/auth/login`

**Request:**
```json
{
  "email": "john@example.com",
  "password": "password123"
}
```

**Response (200 OK):**
```json
{
  "token": "eyJhbGciOiJIUzM4NCJ9...",
  "email": "john@example.com",
  "firstName": "John",
  "lastName": "Doe"
}
```

---

### Categories (Auth required — `Authorization: Bearer <token>`)

| Method | Path                  | Description              |
|--------|-----------------------|--------------------------|
| GET    | `/api/categories`     | List categories (paged)  |
| GET    | `/api/categories/:id` | Get category by ID       |
| POST   | `/api/categories`     | Create category          |
| PUT    | `/api/categories/:id` | Update category          |
| DELETE | `/api/categories/:id` | Delete category          |

#### POST `/api/categories`

**Request:**
```json
{
  "name": "Food",
  "description": "Food and dining expenses"
}
```

**Response (201 Created):**
```json
{
  "id": 1,
  "name": "Food",
  "description": "Food and dining expenses",
  "createdAt": "2026-06-13T01:00:00"
}
```

#### GET `/api/categories?page=0&size=10`

**Response (200 OK):**
```json
{
  "content": [
    {
      "id": 1,
      "name": "Food",
      "description": "Food and dining expenses",
      "createdAt": "2026-06-13T01:00:00"
    }
  ],
  "totalElements": 1,
  "totalPages": 1,
  "size": 10,
  "number": 0
}
```

---

### Transactions (Auth required — `Authorization: Bearer <token>`)

| Method | Path                         | Description                     |
|--------|------------------------------|---------------------------------|
| GET    | `/api/transactions`          | List transactions (paged, filterable) |
| GET    | `/api/transactions/:id`      | Get transaction by ID           |
| POST   | `/api/transactions`          | Create transaction              |
| PUT    | `/api/transactions/:id`      | Update transaction              |
| DELETE | `/api/transactions/:id`      | Delete transaction              |
| GET    | `/api/transactions/summary`  | Monthly spending summary        |

#### POST `/api/transactions`

**Request:**
```json
{
  "amount": 25.50,
  "description": "Lunch at cafe",
  "date": "2026-06-10",
  "categoryId": 1
}
```

**Response (201 Created):**
```json
{
  "id": 1,
  "amount": 25.50,
  "description": "Lunch at cafe",
  "date": "2026-06-10",
  "categoryId": 1,
  "categoryName": "Food",
  "createdAt": "2026-06-13T01:00:00",
  "updatedAt": "2026-06-13T01:00:00"
}
```

#### GET `/api/transactions?categoryId=1&startDate=2026-06-01&endDate=2026-06-30&page=0&size=10`

Supports optional filters:
- `categoryId` — filter by category
- `startDate` / `endDate` — filter by date range (ISO format: `YYYY-MM-DD`)
- `page` / `size` — pagination

#### GET `/api/transactions/summary?month=6&year=2026`

**Response (200 OK):**
```json
{
  "month": 6,
  "year": 2026,
  "totalSpending": 350.00,
  "categoryBreakdown": [
    {
      "categoryId": 1,
      "categoryName": "Food",
      "totalAmount": 200.00,
      "transactionCount": 8
    },
    {
      "categoryId": 2,
      "categoryName": "Travel",
      "totalAmount": 150.00,
      "transactionCount": 3
    }
  ]
}
```

---

### Error Responses

All errors follow a consistent format:

**400 Bad Request (Validation):**
```json
{
  "status": 400,
  "message": "Validation failed",
  "timestamp": "2026-06-13T01:00:00",
  "errors": {
    "email": "Email must be valid",
    "password": "Password must be between 8 and 128 characters"
  }
}
```

**401 Unauthorized:**
```json
{
  "status": 401,
  "message": "Invalid email or password",
  "timestamp": "2026-06-13T01:00:00"
}
```

**404 Not Found:**
```json
{
  "status": 404,
  "message": "Category not found with id: 99",
  "timestamp": "2026-06-13T01:00:00"
}
```

---

## Project Structure

```
src/main/java/com/expensetracker/
├── ExpenseTrackerApplication.java
├── config/
│   └── SecurityConfig.java
├── controller/
│   ├── AuthController.java
│   ├── CategoryController.java
│   └── TransactionController.java
├── dto/
│   ├── request/
│   │   ├── RegisterRequest.java
│   │   ├── LoginRequest.java
│   │   ├── CategoryRequest.java
│   │   └── TransactionRequest.java
│   └── response/
│       ├── AuthResponse.java
│       ├── CategoryResponse.java
│       ├── TransactionResponse.java
│       ├── MonthlySummaryResponse.java
│       └── ErrorResponse.java
├── entity/
│   ├── User.java
│   ├── Category.java
│   └── Transaction.java
├── exception/
│   ├── GlobalExceptionHandler.java
│   ├── ResourceNotFoundException.java
│   ├── UnauthorizedAccessException.java
│   └── DuplicateResourceException.java
├── repository/
│   ├── UserRepository.java
│   ├── CategoryRepository.java
│   └── TransactionRepository.java
├── security/
│   ├── JwtUtil.java
│   └── JwtAuthenticationFilter.java
└── service/
    ├── AuthService.java
    ├── CategoryService.java
    └── TransactionService.java
```

## Testing the Auth Flow

```bash
# 1. Register
curl -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{"firstName":"John","lastName":"Doe","email":"john@example.com","password":"password123"}'

# 2. Login
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"john@example.com","password":"password123"}'

# 3. Use token (replace <TOKEN> with the token from login response)
curl http://localhost:8080/api/categories \
  -H "Authorization: Bearer <TOKEN>"
```

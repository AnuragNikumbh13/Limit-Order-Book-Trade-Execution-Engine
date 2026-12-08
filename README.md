# Limit Order Book & Trade Execution Engine

A backend system that simulates the core order matching workflow of an electronic trading platform.

The system allows authenticated users to place BUY and SELL limit orders and automatically matches compatible orders using **Price-Time Priority**.

It supports partial fills, multiple executions, order status tracking, trade recording, transactional processing, JWT authentication, PostgreSQL persistence, and Power BI analytics.

---

## 🔗 Project Resources

### 🌐 Live Deployment

- 🌐 **Interactive API Documentation (Swagger UI):** [Explore & Test Live APIs](https://limit-order-book-engined.onrender.com/swagger-ui/index.html) :- https://limit-order-book-engined.onrender.com/swagger-ui/index.html – Explore and test the deployed REST APIs using JWT authentication.
> **Note:** The live application may take 1–2 minutes to respond to the first request, as the Render free-tier instance may need time to spin up after inactivity.

- ⚙️ **End-to-End Order Matching Workflow:** [View Complete Workflow](https://github.com/AnuragNikumbh13/Limit-Order-Book-Trade-Execution-Engine/blob/main/docs/order-matching-workflow.md) – Follow a complete API testing scenario covering user registration, JWT authentication, order placement, partial fills, Price-Time Priority, and trade execution.


---

### 🐳 Local / Docker Deployment

The following URLs are accessible when the application is running locally or through Docker with port `8080` exposed.

- **Swagger UI:** `http://localhost:8080/swagger-ui/index.html`
- **OpenAPI JSON:** `http://localhost:8080/v3/api-docs`

---

## 🚀 Tech Stack

| Technology | Purpose |
|------------|---------|
| Java 21 | Backend development |
| Spring Boot | Application framework |
| Spring Web | REST APIs |
| Spring Data JPA | Database persistence |
| Hibernate | ORM |
| Spring Security | Authentication & API security |
| JWT | Stateless authentication |
| BCrypt | Password hashing |
| PostgreSQL | Relational database |
| Maven | Dependency management & build |
| Springdoc OpenAPI / Swagger UI | Interactive API documentation |
| Apache JMeter | Load testing |
| Power BI | Analytics & visualization |
| Postman | API testing |

---

## ✨ Key Features

- User registration
- Email-based login
- BCrypt password hashing
- JWT-based stateless authentication
- BUY and SELL limit orders
- Price-Time Priority matching
- Partial order execution
- Multiple executions for a single order
- Order status tracking
- Remaining quantity tracking
- Trade creation
- Transactional order processing
- Centralized exception handling
- PostgreSQL persistence
- REST APIs for order and trade retrieval
- Power BI analytics dashboard
- Apache JMeter load testing
- Interactive API documentation using Swagger UI
- Request validation for order placement
- Self-trade prevention

---

## 📊 Analytics Dashboard

Power BI is connected to PostgreSQL to visualize trading activity.

The dashboard provides:

- Total Orders
- Total Trades
- BUY vs SELL Distribution
- Order Status Distribution
- Executed Trade Volume by Symbol

### Analytics Flow

```text
Spring Boot
     |
     v
PostgreSQL
     |
     v
Power BI
     |
     v
Analytics Dashboard
```

### Dashboard

![Power BI Dashboard](docs/screenshots/power-bi-dashboard.png)

---

## 🔄 Order Matching Flow

The **Limit Order Book & Trade Execution Engine** receives limit orders through REST APIs and processes them through the matching engine.

For every incoming order, the engine:

1. Identifies eligible opposite-side orders
2. Applies Price-Time Priority
3. Checks price compatibility
4. Calculates the matched quantity
5. Updates remaining quantities
6. Updates order statuses
7. Creates Trade records
8. Persists the changes within a database transaction

### High-Level Flow

```text
                     +----------------------+
                     |       Client         |
                     |      REST API        |
                     +----------+-----------+
                                |
                                v
                     +----------------------+
                     |   Spring Security    |
                     |   JWT Validation     |
                     +----------+-----------+
                                |
                                v
                     +----------------------+
                     |   Order Controller   |
                     +----------+-----------+
                                |
                                v
                     +----------------------+
                     |    Order Service     |
                     +----------+-----------+
                                |
                                v
                     +----------------------+
                     |   Matching Engine    |
                     |  Price-Time Priority |
                     +----------+-----------+
                                |
                     +----------+----------+
                     |                     |
                     v                     v
           +------------------+   +------------------+
           |   Order Entity   |   |  Trade Entity    |
           +--------+---------+   +--------+---------+
                    |                      |
                    +----------+-----------+
                               |
                               v
                     +----------------------+
                     |     PostgreSQL       |
                     +----------------------+
```

The current implementation processes order matching synchronously.

---

## ⚡ Price-Time Priority

The matching engine follows **Price-Time Priority**.

Priority is determined by:

```text
1. Best available price
2. Earlier order at the same price
```

### BUY Order

A BUY order can match when:

```text
BUY Price >= SELL Price
```

For a BUY order, the lowest compatible SELL price gets priority.

```text
Lower SELL price
        ↓
Higher priority
```

### SELL Order

A SELL order can match when:

```text
SELL Price <= BUY Price
```

For a SELL order, the highest compatible BUY price gets priority.

```text
Higher BUY price
        ↓
Higher priority
```

If multiple eligible orders have the same price, the earlier created order is considered first.

### Matching Example

Consider the following SELL orders:

```text
SELL Order #101
Price    = 2500
Quantity = 6

SELL Order #102
Price    = 2500
Quantity = 4
```

Now a BUY order arrives:

```text
BUY Order
Price    = 2500
Quantity = 5
```

The matching engine processes:

```text
BUY 5 @ 2500
      |
      v
SELL #101
6 @ 2500
      |
      v
Execute 5
      |
      +------------------+
      |                  |
      v                  v
BUY remaining = 0    SELL remaining = 1
FILLED              PARTIALLY_FILLED
```

A Trade record is created:

```text
Trade
Symbol   = RELIANCE
Price    = 2500
Quantity = 5
```

### Self-Trade Prevention

The matching engine prevents a user from trading against their own resting order.

When an incoming order encounters an otherwise eligible resting order belonging to the same user:

1. The matching engine skips that resting order.
2. It continues evaluating other eligible opposite-side orders.
3. Eligible orders belonging to other users can still be matched according to the matching priority rules.
4. The skipped same-user order is not executed or modified by that match attempt.

This implementation uses a **skip-and-continue policy**, rather than rejecting the incoming order or cancelling the resting order.

The policy prevents self-trades while allowing the matching engine to continue processing other eligible orders.

---

## 🧩 Partial & Multiple Execution

The engine supports partial fills when the quantities of matching orders are different.

For every match:

```text
Matched Quantity =
min(Incoming Remaining Quantity,
    Existing Remaining Quantity)
```

Example:

```text
BUY 10
  |
  +----> SELL 4  → Trade 4
  |
  +----> SELL 3  → Trade 3
  |
  +----> SELL 3  → Trade 3
```

Result:

```text
BUY Order
Original Quantity  = 10
Remaining Quantity = 0
Status             = FILLED
```

Three separate Trade records are generated.

### Order Lifecycle

Orders move through the following states:

```text
    OPEN
      |
      +----------------------+
      |                      |
      v                      v
PARTIALLY_FILLED          FILLED
      |
      v
    FILLED
```

| Status | Meaning |
|--------|---------|
| OPEN | Order has remaining quantity and is available for matching |
| PARTIALLY_FILLED | Part of the order has been executed |
| FILLED | Entire order quantity has been executed |

---

## 🔐 Security

The application uses **Spring Security with JWT-based stateless authentication**.

### Authentication Flow

```text
+----------+
|  Client  |
+----+-----+
     |
     | POST /login
     v
+------------+
| UserService|
+-----+------+
      |
      | Verify Email + Password
      v
+-------------+
| BCrypt Hash |
| Verification|
+------+------+
       |
       v
+-------------+
| JWT Service |
+------+------+
       |
       v
    JWT Token
       |
       v
     Client
```

For protected APIs:

```text
Client
  |
  | Authorization: Bearer <JWT>
  v
JwtAuthenticationFilter
  |
  v
Validate JWT
  |
  v
Spring Security
  |
  v
Protected Controller
```

### Public APIs

```text
POST /userRegistration
POST /login
```

### Protected APIs

All other business APIs require authentication.

### Security Measures

- JWT authentication
- Stateless sessions
- BCrypt password hashing
- Request validation
- Centralized exception handling
- Password excluded from JSON responses
- Sensitive values not logged
- Invalid or expired JWT requests rejected with HTTP 401 Unauthorized
- Self-trade prevention during order matching

---

## 📡 API Overview

### User APIs

| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/userRegistration` | Register user |
| POST | `/login` | Authenticate user and receive JWT |

### Order APIs

| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/orders` | Place BUY / SELL order |
| GET | `/orders` | Retrieve all orders |
| GET | `/orders/{id}` | Retrieve order by ID |
| GET | `/orders/user/{userId}` | Retrieve orders by user |

### Trade APIs

| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | `/trades` | Retrieve all trades |
| GET | `/trades/{id}` | Retrieve trade by ID |

### Swagger API Documentation

The application provides interactive API documentation through Swagger UI.

Once the Spring Boot application is running, access:

**Swagger UI:**

```text
http://localhost:8080/swagger-ui/index.html
```

**OpenAPI Specification:**

```text
http://localhost:8080/v3/api-docs
```

Swagger UI allows users to:

- Explore available REST API endpoints.
- View HTTP methods, request bodies and response information.
- Execute API requests directly from the browser.
- Test protected endpoints using JWT authentication.
- Inspect successful and unsuccessful API responses.

### JWT Authorization in Swagger

To access protected APIs through Swagger UI:

1. Register a user using `POST /userRegistration`.
2. Log in using `POST /login`.
3. Copy the JWT returned by the login API.
4. Click the **Authorize** button in Swagger UI.
5. Paste only the JWT token. Swagger adds the `Bearer` prefix automatically.
6. Click **Authorize** and close the dialog.
7. Execute protected APIs such as `POST /orders`, `GET /orders` and `GET /trades`.

The token is automatically included in subsequent protected API requests.

## API Testing Guide

The project includes a complete end-to-end API testing workflow that demonstrates user registration, JWT authentication, order placement, partial execution, and trade matching.

Follow the dedicated guide to execute the complete scenario using Swagger UI:

**[End-to-End Order Matching Workflow](docs/order-matching-workflow.md)**

The workflow demonstrates:

- Registration and authentication of two users.
- One SELL order for 10 TCS shares.
- Two BUY orders for 4 and 6 shares.
- Partial and complete order execution.
- Price-time priority and resting-order price execution.
- Order status verification.
- Trade history retrieval.

All request payloads are provided in copy-paste-ready JSON format.

### Order Processing

```text
POST /orders
      |
      v
JWT Authentication
      |
      v
Order Controller
      |
      v
Order Service
      |
      v
Matching Engine
      |
      v
Price-Time Priority
      |
      v
Order / Trade Updates
      |
      v
PostgreSQL
```

---

## 🗄️ Database

PostgreSQL is used as the primary relational database.

The core entities are:

```text
+----------------+
|     USERS      |
+----------------+
| id             |
| username       |
| email          |
| password       |
| availableBalance|
| blockedBalance |
| createdAt      |
| updatedAt      |
+-------+--------+
        |
        | 1
        |
        | N
        v
+----------------+
|     ORDERS     |
+----------------+
| id             |
| user_id        |
| symbol         |
| orderType      |
| quantity       |
| remainingQty   |
| price          |
| orderStatus    |
| createdAt      |
+-------+--------+
        |
        | 1
        |
        | N
        v
+----------------+
|     TRADE      |
+----------------+
| id             |
| symbol         |
| price          |
| quantity       |
| buy_order_id   |
| sell_order_id  |
+----------------+
```

**Balance fields note:** The `availableBalance` and `blockedBalance` fields exist in the user schema, but balance reservation and enforcement are not implemented in Version 1. Order placement and trade execution do not currently enforce wallet balance checks.

### Transaction Management

Order placement and matching are processed inside a database transaction.

```text
POST /orders
      |
      v
Create Order
      |
      v
Matching Engine
      |
      +------> Update Orders
      |
      +------> Create Trade
      |
      v
Commit Transaction
```

If an unchecked failure occurs during transactional processing:

```text
Order Update
     +
Trade Creation
     +
Other DB Changes
     |
     v
   Failure
     |
     v
   Rollback
```

This prevents partially persisted database state.

---

## 🧪 Testing & Performance

### Automated Unit Testing

The project uses **JUnit 5 and Mockito** to test service-layer business logic independently of external dependencies.

Test classes are located under src/test/java/com/anurag/lob/

Automated tests cover:

- Exact and partial order execution
- No-match scenarios
- Price-Time Priority
- Multiple-order execution
- Trade execution at the resting order price
- Self-trade prevention
- Skipping own orders while matching eligible orders from other users
- Order persistence and matching invocation
- Spring application context loading

Mockito is used to mock repository dependencies, isolate service-layer logic, and verify interactions such as order persistence and trade creation.

**Run automated tests:**

Windows:

```bash
mvnw.cmd test
```

Linux / macOS:

```bash
./mvnw test
```

### Functional Testing

The matching engine was tested using multiple scenarios:

- No matching order
- Exact order match
- Partial fill of existing order
- Partial fill of incoming order
- Multiple executions
- Price-Time Priority
- Order status transitions
- Trade creation
- Self-trade prevention

### Security Testing

Tested scenarios include:

- Successful registration
- Duplicate registration
- Successful login
- Invalid password
- Non-existent email
- Invalid login request validation
- Protected API access using JWT
- Invalid JWT authentication
- Missing JWT authentication

### API Validation Testing

Order placement request validation was tested using invalid request data.

Examples include:

- Zero or negative quantity
- Invalid or missing required fields
- Invalid price values

Invalid requests are rejected with HTTP 400 Bad Request.

### Transaction Testing

Rollback behavior was verified by intentionally triggering an unchecked failure during transactional processing and confirming that associated database changes were rolled back.

### Performance Testing

The application was load tested using **Apache JMeter**.

#### Test Configuration

```text
Concurrent Threads : 200
Iterations/Thread  : 250
Total Requests     : 50,000
Errors             : 0
```

#### Observed Results

```text
Total Requests : 50,000
Errors         : 0
Throughput     : 112.3 requests/second
Average Time   : 1,727 ms
Maximum Time   : 5,608 ms
```

These results were observed in the local development environment.

They represent an actual benchmark of the current synchronous implementation and are **not intended to represent production-scale high-frequency trading performance**.

## 📸 Screenshots

The following screenshots demonstrate the API documentation, authentication, order execution and request validation workflows.

### Swagger API Documentation

![Swagger Overview](docs/screenshots/swagger-overview.png)

*Interactive API documentation displaying the available endpoints.*

### User Registration

![User Registration](docs/screenshots/user-registration.png)

*Successful user registration through the REST API.*

### JWT Authorization

![JWT Authorization](docs/screenshots/jwt-authorization.png)

*Bearer JWT authorization configured in Swagger UI for protected endpoints.*

### Exact Order Fill

![Exact Fill](docs/screenshots/exact-fill.png)

*Both BUY and SELL orders are completely filled after matching.*

### Partial Order Fill

![Partial Fill](docs/screenshots/partial-fill.png)

*Partial execution updates the remaining quantity and order status.*

### Unmatched Orders

![No Match](docs/screenshots/no-match.png)

*When no compatible opposite-side order exists, orders remain OPEN.*

### Invalid JWT Authentication

![Invalid JWT](docs/screenshots/invalid-jwt.png)

*Invalid JWT token rejected with HTTP 401 Unauthorized.*

### Request Validation

![Validation Error](docs/screenshots/validation-error.png)

*Invalid order request rejected with HTTP 400 Bad Request.*

### Power BI Dashboard

![Power BI Dashboard](docs/screenshots/power-bi-dashboard.png)

### Order Matching Result

The following example demonstrates a partial fill:

```text
BUY RELIANCE
Quantity          = 5
Price             = 2500
Remaining         = 0
Status            = FILLED

SELL RELIANCE
Quantity          = 6
Price             = 2500
Remaining         = 1
Status            = PARTIALLY_FILLED
```

![Order Matching Result](docs/screenshots/order-matching-result.png)

### Trade History

The resulting Trade record:

```text
Trade ID  = 15
Symbol    = RELIANCE
Price     = 2500
Quantity  = 5
```

![Trade History](docs/screenshots/trade-history.png)

---

## 📁 Project Structure

```text
Limit-Order-Book-Trade-Execution-Engine/
│
├── docs/
│   ├── screenshots/
│   │   ├── swagger-overview.png
│   │   ├── user-registration.png
│   │   ├── jwt-authorization.png
│   │   ├── exact-fill.png
│   │   ├── partial-fill.png
│   │   ├── no-match.png
│   │   ├── invalid-jwt.png
│   │   ├── validation-error.png
│   │   ├── power-bi-dashboard.png
│   │   ├── order-matching-result.png
│   │   └── trade-history.png
│   │
│   ├── 01_Project_Vision.md
│   ├── 02_Business_Requirements.md
│   ├── 03_Functional_Requirements.md
│   ├── 04_Non_Functional_Requirements.md
│   ├── 05_System_Architecture.md
│   ├── 06_Database_Design.md
│   ├── 06_Design_Decisions.md
│   ├── 07_API_Design.md
│   ├── 08_Matching_Engine_Design.md
│   ├── 09_Concurrency_Design.md
│   ├── 10_Security_Design.md
│   ├── 11_Analytics_Design.md
│   ├── 12_Testing_Strategy.md
│   ├── 13_Future_Enhancements.md
│   └── order-matching-workflow.md
│
├── postman/
│   └── Limit-Order-Book-Trade-Execution-Engine.postman_collection.json
│
├── src/
│
├── .gitignore
├── pom.xml
├── Dockerfile
├── docker-compose.yml
├── .dockerignore
├── .env.example
├── mvnw
├── mvnw.cmd
└── README.md

```

---

## ▶️ How to Run

Choose one of the following options to run the application.

### 🐳 Option A: Run with Docker (Recommended)

**Prerequisites**

- Docker Desktop (Windows / macOS) or Docker Engine with Docker Compose (Linux).

#### 1. Clone the Repository

```bash
git clone https://github.com/AnuragNikumbh13/Limit-Order-Book-Trade-Execution-Engine.git

cd Limit-Order-Book-Trade-Execution-Engine
```

#### 2. Configure Environment Variables

Create your local environment configuration file from the example.

**Windows PowerShell:**

```powershell
Copy-Item .env.example .env
```

**Linux / macOS:**

```bash
cp .env.example .env
```

Generate a secure Base64-encoded JWT secret.

**Linux / macOS (OpenSSL):**

```bash
openssl rand -base64 32
```

**Windows PowerShell:**

```powershell
$bytes = New-Object byte[] 32
[System.Security.Cryptography.RandomNumberGenerator]::Fill($bytes)
[Convert]::ToBase64String($bytes)
```

Open `.env` and configure your credentials:

```dotenv
DB_USERNAME=postgres
DB_PASSWORD=your_database_password

JWT_SECRET=paste_your_generated_secret_here
JWT_EXPIRATION=86400000
```

**Important:**

- Use a Base64-encoded JWT secret that decodes to at least 32 bytes for HS256.
- Keep your `.env` file private. Never commit it or share its contents.
- `.env.example` is provided as a configuration template.

#### 3. Build and Start the Containers

Run:

```bash
docker compose up --build -d
```

Docker Compose automatically:

- Builds the Spring Boot application using the multi-stage Dockerfile.
- Creates the PostgreSQL container.
- Configures the application to connect to PostgreSQL.
- Waits for the database health check before starting Spring Boot.
- Creates a persistent Docker volume for PostgreSQL data.

#### 4. Verify Running Containers

```bash
docker compose ps
```

Both containers should be running, and PostgreSQL should report a healthy status.

To inspect application logs:

```bash
docker compose logs app
```

#### 5. Access the Application

**Swagger UI:**

```text
http://localhost:8080/swagger-ui/index.html
```

**OpenAPI Specification:**

```text
http://localhost:8080/v3/api-docs
```

Register a user, log in to obtain a JWT, authorize Swagger, and test the protected order and trade APIs.

**Port Conflicts:**

If host port `5432` (PostgreSQL) or `8080` (Spring Boot) is already in use, change the host-side port in `docker-compose.yml`.

For example:

```yaml
ports:
  - "5433:5432"  # PostgreSQL
```

```yaml
ports:
  - "8081:8080"  # Spring Boot
```

If you change the Spring Boot host port to `8081`, access Swagger at:

```text
http://localhost:8081/swagger-ui/index.html
```

The container continues using its internal port `8080`.

#### 6. Stop the Application

```bash
docker compose down
```

This stops and removes the containers and network while preserving the PostgreSQL data volume.

**To remove the PostgreSQL volume and its stored data as well:**

```bash
docker compose down -v
```

Use this command only when you intentionally want to delete the Docker database and all its persisted data.

#### Docker Architecture

```text
             Client / Swagger UI
                    |
                    v
              localhost:8080
                    |
                    v
          +----------------------+
          |  Spring Boot App     |
          |  Docker Container    |
          +----------+-----------+
                    |
                    v
          +----------------------+
          |  PostgreSQL          |
          |  Docker Container    |
          +----------+-----------+
                    |
                    v
             Persistent Volume
```

The application and database run independently in their own containers and communicate through the Docker Compose network.

---

### 💻 Option B: Run Locally

**Prerequisites**

- Java 21
- PostgreSQL
- Postman (optional, for API testing)

#### 1. Clone the Repository

```bash
git clone https://github.com/AnuragNikumbh13/Limit-Order-Book-Trade-Execution-Engine.git

cd Limit-Order-Book-Trade-Execution-Engine
```

#### 2. Create the PostgreSQL Database

Connect to PostgreSQL and execute:

```sql
CREATE DATABASE hft_order_matching_engine;
```

#### 3. Configure Environment Variables

Configure the following environment variables in Windows PowerShell before starting the application.

```powershell
$env:DB_USERNAME="postgres"
$env:DB_PASSWORD="your_database_password"
$env:JWT_SECRET="your_base64_encoded_jwt_secret"
$env:JWT_EXPIRATION="86400000"
```

Generate a secure Base64-encoded JWT secret using:

```powershell
$bytes = New-Object byte[] 32
[System.Security.Cryptography.RandomNumberGenerator]::Fill($bytes)
[Convert]::ToBase64String($bytes)
```

Copy the generated secret into `JWT_SECRET`.

**Important:**
- The JWT secret must be Base64-encoded and decode to at least 32 bytes for HS256.
- These environment variables apply only to the current PowerShell session.
- Never commit real database credentials or JWT secrets to GitHub.

#### 4. Start the Application

**Windows:**

```powershell
.\mvnw.cmd spring-boot:run
```

**Linux / macOS:**

```bash
./mvnw spring-boot:run
```

#### 5. Access the Application

**Swagger UI:**

```text
http://localhost:8080/swagger-ui/index.html
```

**OpenAPI Specification:**

```text
http://localhost:8080/v3/api-docs
```

You can also use Postman to test the REST APIs.

Use the JWT received from the login API to authorize protected endpoints. Paste only the token into the Swagger authorization dialog; Swagger automatically adds the `Bearer` prefix.

### Postman

A Postman collection is included in the `postman/` directory.

The collection covers:

```text
User Registration
       ↓
Login
       ↓
Receive JWT
       ↓
Place Orders
       ↓
Order Matching
       ↓
Retrieve Orders
       ↓
Retrieve Trades
```

The protected APIs should be called using the JWT received from the login API.

---

## 📚 Documentation

Detailed technical and business documentation is available in the `docs/` directory.

| Document | Purpose |
|----------|---------|
| `01_Project_Vision.md` | Project purpose and scope |
| `02_Business_Requirements.md` | Business-level requirements |
| `03_Functional_Requirements.md` | System behavior |
| `04_Non_Functional_Requirements.md` | Performance, security, reliability and quality requirements |
| `05_System_Architecture.md` | Application architecture |
| `06_Database_Design.md` | Database and entity design |
| `06_Design_Decisions.md` | Important technical decisions |
| `07_API_Design.md` | REST API specifications |
| `08_Matching_Engine_Design.md` | Matching algorithm and execution rules |
| `09_Concurrency_Design.md` | Current synchronous concurrency model |
| `10_Security_Design.md` | Authentication and security architecture |
| `11_Analytics_Design.md` | Power BI analytics design |
| `12_Testing_Strategy.md` | Functional, security and load testing |
| `13_Future_Enhancements.md` | Potential improvements beyond Version 1 |

---

## 📌 Version 1 Scope

The current implementation focuses on the core order matching workflow.

### Implemented

```text
User Registration
       ↓
JWT Authentication
       ↓
BUY / SELL Limit Orders
       ↓
Price-Time Priority
       ↓
Partial Fills
       ↓
Multiple Executions
       ↓
Trade Creation
       ↓
PostgreSQL Persistence
       ↓
Power BI Analytics
```

### Not Implemented in Version 1

- Balance reservation
- Trade settlement
- Portfolio / holdings management
- Deposits and withdrawals
- Market orders
- Stop-loss orders
- Order cancellation
- Live market data
- Asynchronous matching
- Distributed matching
- Kafka / event streaming
- Redis caching
- WebSocket live updates
- Microservices architecture
- Production-scale HFT optimization

These are considered future enhancements rather than current system capabilities.

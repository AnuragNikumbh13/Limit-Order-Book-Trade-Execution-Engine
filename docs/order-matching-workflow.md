## Example End-to-End Order Matching Workflow

The following example demonstrates a complete order-matching lifecycle involving two users, one SELL order, and two BUY orders.

It illustrates user registration, JWT authentication, order placement, partial execution, complete execution, and trade-history retrieval through REST APIs.

All operations can be performed directly through Swagger UI.

### Scenario

Two users participate in a TCS order-matching scenario:

| User | Role | Action |
|---|---|---|
| Alice | Seller | Places a SELL order for 10 TCS shares |
| Bob | Buyer | Places a BUY order for 4 shares, followed by another BUY order for 6 shares |

**Order details:**

```text
Symbol: TCS

SELL Order:
Quantity: 10
Price: ₹3,500

First BUY Order:
Quantity: 4
Price: ₹3,502

Second BUY Order:
Quantity: 6
Price: ₹3,500
```

The matching engine processes incoming orders against eligible resting orders, supports partial fills, and executes trades at the resting order's price.

---

### Step 1 — Register the Seller

**Endpoint:** `POST /userRegistration`

Open Swagger UI and execute the registration endpoint.

**Request Body:**

```json
{
  "username": "alice_seller",
  "email": "alice.seller@example.com",
  "password": "Alice@123"
}
```

This creates the first user account.

### Step 2 — Register the Buyer

**Endpoint:** `POST /userRegistration`

Register the second user.

**Request Body:**

```json
{
  "username": "bob_buyer",
  "email": "bob.buyer@example.com",
  "password": "Bob@12345"
}
```

The system now has two separate users who can participate in order matching.

### Step 3 — Login as the Seller

**Endpoint:** `POST /login`

Alice logs in using her registered credentials.

**Request Body:**

```json
{
  "email": "alice.seller@example.com",
  "password": "Alice@123"
}
```

Copy the returned JWT token.

In Swagger UI, click **Authorize** and provide the seller's JWT token using the format requested by the security scheme.

Subsequent protected requests will execute under Alice's authenticated identity.

### Step 4 — Seller Places a SELL Order

**Endpoint:** `POST /orders`

Alice places a SELL order for 10 TCS shares at ₹3,500 per share.

**Request Body:**

```json
{
  "symbol": "TCS",
  "orderType": "SELL",
  "quantity": 10,
  "price": 3500
}
```

**Expected Order State:**

```text
Order Type        : SELL
Symbol            : TCS
Original Quantity : 10
Remaining Quantity: 10
Price             : ₹3,500
Order Status      : OPEN
```

At this point, there is no eligible BUY order available for matching.

Therefore, Alice's SELL order remains in the order book as a resting order.

### Step 5 — Login as the Buyer

**Endpoint:** `POST /login`

Bob logs in using his registered credentials.

**Request Body:**

```json
{
  "email": "bob.buyer@example.com",
  "password": "Bob@12345"
}
```

Copy Bob's returned JWT token.

Open Swagger's **Authorize** dialog and replace Alice's token with Bob's token.

The following BUY orders will now be placed under Bob's authenticated identity.

### Step 6 — Buyer Places the First BUY Order

**Endpoint:** `POST /orders`

Bob places a BUY order for 4 TCS shares at ₹3,502.

**Request Body:**

```json
{
  "symbol": "TCS",
  "orderType": "BUY",
  "quantity": 4,
  "price": 3502
}
```

**Matching Engine Execution:**

The incoming BUY order has a limit price of ₹3,502, while Alice's resting SELL order has a limit price of ₹3,500.

Since the incoming BUY price is greater than the resting SELL price, the orders are eligible for matching.

**Why is the trade executed at ₹3,500 instead of ₹3,502?**

The matching engine follows the **resting order price execution rule**.

- Alice's SELL order was already resting in the order book.
- Bob's BUY order arrived afterward as the incoming order.
- The execution takes place at the price of the resting order.

Therefore:

```text
Resting SELL Price  = ₹3,500
Incoming BUY Price  = ₹3,502

Trade Execution Price = ₹3,500
```

Bob's BUY limit price represents the maximum price he is willing to pay. Since the resting SELL order is available at ₹3,500, the trade executes at that price.

**Execution Result:**

```text
SELL Original Quantity  = 10
BUY Incoming Quantity   = 4

Executed Quantity       = 4
Remaining SELL Quantity = 6
Remaining BUY Quantity  = 0

Trade Execution Price   = ₹3,500
```

**Expected Order States:**

```text
Alice's SELL Order:
Original Quantity  : 10
Remaining Quantity : 6
Status             : PARTIALLY_FILLED

Bob's First BUY Order:
Original Quantity  : 4
Remaining Quantity : 0
Status             : FILLED
```

The matching engine creates a trade record for the executed quantity of 4 shares.

### Step 7 — Buyer Places the Second BUY Order

**Endpoint:** `POST /orders`

Bob places another BUY order for the remaining 6 TCS shares at ₹3,500.

**Request Body:**

```json
{
  "symbol": "TCS",
  "orderType": "BUY",
  "quantity": 6,
  "price": 3500
}
```

**Matching Engine Execution:**

Alice's resting SELL order now has 6 shares remaining at ₹3,500.

Bob's incoming BUY order is also priced at ₹3,500.

Since the BUY and SELL prices are equal, the orders are eligible for matching.

The resting SELL order was created first, so its price is used for execution.

```text
Resting SELL Price  = ₹3,500
Incoming BUY Price  = ₹3,500

Trade Execution Price = ₹3,500
```

**Execution Result:**

```text
Remaining SELL Quantity = 6
Incoming BUY Quantity   = 6

Executed Quantity       = 6
Remaining SELL Quantity = 0
Remaining BUY Quantity  = 0

Trade Execution Price   = ₹3,500
```

**Expected Order States:**

```text
Alice's SELL Order:
Original Quantity  : 10
Remaining Quantity : 0
Status             : FILLED

Bob's First BUY Order:
Original Quantity  : 4
Remaining Quantity : 0
Status             : FILLED

Bob's Second BUY Order:
Original Quantity  : 6
Remaining Quantity : 0
Status             : FILLED
```

The original SELL order has now been completely fulfilled through two separate executions.

### Step 8 — Retrieve All Orders

**Endpoint:** `GET /orders`

Open this endpoint in Swagger and execute it.

The response allows the team lead to inspect all three submitted orders.

**Expected Order Summary:**

| User | Order Type | Symbol | Quantity | Remaining Quantity | Status |
|---|---|---|---:|---:|---|
| Alice | SELL | TCS | 10 | 0 | FILLED |
| Bob | BUY | TCS | 4 | 0 | FILLED |
| Bob | BUY | TCS | 6 | 0 | FILLED |

The actual response also includes fields such as order ID, price, and creation timestamp.

### Step 9 — Retrieve Individual Order Details

**Endpoint:** `GET /orders/{id}`

Use the order IDs returned by the order-placement responses or `GET /orders`.

For example:

```text
GET /orders/1
```

This allows inspection of an individual order, including:

- Order ID
- Symbol
- Order Type
- Original Quantity
- Remaining Quantity
- Price
- Order Status
- Creation Timestamp

The seller's order is particularly important to inspect because it transitions from `OPEN` to `PARTIALLY_FILLED` and finally to `FILLED`.

### Step 10 — Retrieve User-Specific Orders

**Endpoint:** `GET /orders/user/{userId}`

Use the `userId` returned in the respective login response.

For example:

```text
GET /orders/user/1
```

This retrieves Alice's orders.

```text
GET /orders/user/2
```

This retrieves Bob's orders.

This endpoint helps verify which orders belong to each user.

### Step 11 — Retrieve Executed Trades

**Endpoint:** `GET /trades`

Execute this endpoint to retrieve the trade records generated by the matching engine.

**Expected Trade Summary:**

| Trade | Symbol | BUY Limit Price | SELL Resting Price | Execution Price | Quantity |
|---|---|---:|---:|---:|---:|
| Trade 1 | TCS | ₹3,502 | ₹3,500 | **₹3,500** | 4 |
| Trade 2 | TCS | ₹3,500 | ₹3,500 | **₹3,500** | 6 |
| **Total** | **TCS** | | | | **10** |

Two separate trade records are generated because Alice's original SELL order is fulfilled through two incoming BUY orders.

### Step 12 — Retrieve Individual Trade Details

**Endpoint:** `GET /trades/{id}`

Use the trade IDs returned by `GET /trades`.

For example:

```text
GET /trades/1
```

```text
GET /trades/2
```

This allows inspection of individual executions, including the traded symbol, execution price, and quantity.

---

### Understanding Resting Order Price Execution

The matching engine follows the resting order price execution rule.

When an incoming order matches an eligible resting order, the trade executes at the resting order's price rather than the incoming order's limit price.

**Example — First BUY Order:**

```text
Alice's resting SELL order = ₹3,500
Bob's incoming BUY order   = ₹3,502

Execution Price            = ₹3,500
```

Bob is willing to pay up to ₹3,502, but the available resting SELL order is priced at ₹3,500. Therefore, the trade executes at ₹3,500.

**Example — Second BUY Order:**

```text
Alice's resting SELL order = ₹3,500
Bob's incoming BUY order   = ₹3,500

Execution Price            = ₹3,500
```

Both orders have the same price, so the trade also executes at ₹3,500.

This demonstrates two important matching-engine behaviours:

1. **Price Eligibility:** A BUY order can match a SELL order when its limit price is equal to or greater than the SELL price.
2. **Resting Order Price Execution:** The execution price is determined by the resting order, not the incoming order's limit price.

Price-time priority determines which eligible resting order is selected first, while the resting-order price rule determines the execution price.

---

### Final Execution Summary

The complete workflow produces the following result:

```text
                 Alice (Seller)
                       |
                       |
                SELL 10 TCS
                  @ ₹3,500
                       |
                       v
                  ORDER BOOK
                       |
             +---------+---------+
             |                   |
             v                   v
        Bob BUY 4            Bob BUY 6
        @ ₹3,502             @ ₹3,500
             |                   |
             v                   v
          TRADE 1              TRADE 2
          4 shares             6 shares
          @ ₹3,500             @ ₹3,500
             |                   |
             +---------+---------+
                       |
                       v
               TOTAL EXECUTED: 10
                       |
                       v
                SELL ORDER: FILLED
                BUY ORDER 1: FILLED
                BUY ORDER 2: FILLED
```

### What This Workflow Demonstrates

- User registration and JWT-based authentication.
- Separate order ownership for multiple users.
- REST-based order submission.
- Price eligibility during order matching.
- Price-time priority for selecting eligible resting orders.
- Execution at the resting order's price.
- Partial order execution.
- Multiple executions against a single resting order.
- Remaining quantity tracking.
- Automatic order-status transitions.
- Trade record generation.
- Order and trade-history retrieval through REST APIs.

**Note:** This workflow demonstrates the order-matching and trade-recording functionality of the engine. It does not represent actual stock-exchange execution, fund settlement, or brokerage integration.
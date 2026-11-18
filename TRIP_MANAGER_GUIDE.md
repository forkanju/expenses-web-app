# Trip Manager — Architecture, Integration & API Guide

A collaborative trip expense management module integrated directly into the **Expenses Web App** (`com.forkan.expenses`). It empowers multiple authenticated users to participate in shared trips, record expenses, split costs among flexible subsets of members, track individual target budgets, and compute deterministic debt settlements using greedy simplification.

---

## Table of Contents
1. [Module Architecture](#1-module-architecture)
2. [Database Schema & Migration](#2-database-schema--migration)
3. [Security, Roles & Authorization](#3-security-roles--authorization)
4. [Flexible Cost Splitting Engine](#4-flexible-cost-splitting-engine)
5. [Settlement Engine & Debt Simplification](#5-settlement-engine--debt-simplification)
6. [Target Budget Tracking](#6-target-budget-tracking)
7. [REST API Reference for Web & Android](#7-rest-api-reference-for-web--android)
8. [Frontend Features & Usage](#8-frontend-features--usage)
9. [Verification & Test Suite](#9-verification--test-suite)

---

## 1. Module Architecture

The module lives under `com.forkan.expenses.trip` and follows clean, layered Spring Boot conventions:

```text
com.forkan.expenses.trip/
├── entity/
│   ├── Trip.java                   # Trip entity with status & dates
│   ├── TripMember.java             # Membership, roles, target budget, user link
│   ├── TripCategory.java           # Trip categories (system defaults & custom)
│   ├── TripExpense.java            # Expenses recorded within a trip
│   ├── TripExpenseSplit.java       # Exact per-member share allocations
│   ├── TripSettlementPayment.java  # Recorded reimbursement payments between members
│   └── TripInvitation.java         # Secure token-based invitation links
│
├── enums/
│   ├── TripStatus.java             # ACTIVE, COMPLETED, CANCELLED
│   ├── TripMemberRole.java         # OWNER, MEMBER
│   ├── TripMemberStatus.java       # ACTIVE, INVITED, REMOVED
│   ├── SplitType.java              # EQUAL, CUSTOM_AMOUNT
│   ├── SettlementStatus.java       # PENDING, COMPLETED, CANCELLED
│   └── InvitationStatus.java       # PENDING, ACCEPTED, DECLINED, EXPIRED
│
├── repository/
│   ├── TripRepository.java
│   ├── TripMemberRepository.java
│   ├── TripCategoryRepository.java
│   ├── TripExpenseRepository.java
│   ├── TripExpenseSplitRepository.java
│   ├── TripSettlementPaymentRepository.java
│   └── TripInvitationRepository.java
│
├── service/
│   ├── TripSecurityService.java    # Authorization helper, user context & membership checks
│   ├── TripService.java            # Trip CRUD, lifecycle (completion, reopening)
│   ├── TripMemberService.java      # Member invites, budget adjustments, removal guards
│   ├── TripCategoryService.java    # Default category seeding & custom category CRUD
│   ├── TripSplitService.java       # Equal & custom cost allocation with remainder distribution
│   ├── TripExpenseService.java     # Expense management with split persistence
│   ├── TripSettlementService.java  # Financial balance matrix, debt simplification & payments
│   └── TripSummaryService.java     # Consolidated dashboard aggregation
│
├── controller/
│   ├── TripController.java         # /api/trips
│   ├── TripMemberController.java   # /api/trips/{id}/members & /api/trips/invitations
│   ├── TripCategoryController.java # /api/trips/{id}/categories
│   ├── TripExpenseController.java  # /api/trips/{id}/expenses
│   ├── TripSettlementController.java# /api/trips/{id}/settlements
│   └── TripSummaryController.java  # /api/trips/{id}/summary
│
├── dto/                            # Strongly typed request/response contracts
└── exception/                      # Domain exceptions mapped via ApiExceptionHandler
```

---

## 2. Database Schema & Migration

### 2.1 DatabaseIndexMigrationRunner Migration V4
Migration V4 automatically runs during application startup (`DatabaseIndexMigrationRunner.java`), creating 7 normalized tables compatible with both **TiDB Cloud (MySQL 8.0)** and **H2**:

1. **`trips`**:
   - `id BIGINT AUTO_INCREMENT PRIMARY KEY`
   - `name VARCHAR(150) NOT NULL`
   - `description VARCHAR(500)`
   - `destination VARCHAR(150)`
   - `start_date DATE`, `end_date DATE`
   - `created_by_user_id BIGINT NOT NULL`
   - `currency_code VARCHAR(10) DEFAULT 'BDT'`
   - `status VARCHAR(20) DEFAULT 'ACTIVE'`
   - `created_at TIMESTAMP`, `updated_at TIMESTAMP`

2. **`trip_members`**:
   - `id BIGINT AUTO_INCREMENT PRIMARY KEY`
   - `trip_id BIGINT NOT NULL` (FK: `trips.id`)
   - `user_id BIGINT NULL` (FK: `users.id`, nullable for unlinked/invited members)
   - `display_name VARCHAR(100) NOT NULL`
   - `invited_email VARCHAR(150)`
   - `target_budget DECIMAL(12, 2) NULL` (Optional planning figure; NULL when unset)
   - `role VARCHAR(20) DEFAULT 'MEMBER'` (`OWNER`, `MEMBER`)
   - `status VARCHAR(20) DEFAULT 'ACTIVE'` (`ACTIVE`, `INVITED`, `REMOVED`)
   - `joined_at TIMESTAMP`, `created_at TIMESTAMP`
   - *Index*: `idx_trip_members_trip_user (trip_id, user_id)`

3. **`trip_categories`**:
   - `id BIGINT AUTO_INCREMENT PRIMARY KEY`
   - `trip_id BIGINT NOT NULL` (FK: `trips.id`)
   - `name VARCHAR(80) NOT NULL`
   - `icon VARCHAR(50)` (e.g. `utensils`, `car`, `hotel`, `ticket`)
   - `is_system BOOLEAN DEFAULT FALSE`
   - `created_at TIMESTAMP`

4. **`trip_expenses`**:
   - `id BIGINT AUTO_INCREMENT PRIMARY KEY`
   - `trip_id BIGINT NOT NULL` (FK: `trips.id`)
   - `paid_by_member_id BIGINT NOT NULL` (FK: `trip_members.id`)
   - `created_by_user_id BIGINT NOT NULL`
   - `title VARCHAR(150)`
   - `amount DECIMAL(12, 2) NOT NULL`
   - `category_id BIGINT NOT NULL` (FK: `trip_categories.id`)
   - `note VARCHAR(500)`
   - `expense_date DATE NOT NULL`
   - `split_type VARCHAR(20) DEFAULT 'EQUAL'` (`EQUAL`, `CUSTOM_AMOUNT`)
   - `created_at TIMESTAMP`, `updated_at TIMESTAMP`

5. **`trip_expense_splits`**:
   - `id BIGINT AUTO_INCREMENT PRIMARY KEY`
   - `expense_id BIGINT NOT NULL` (FK: `trip_expenses.id`)
   - `member_id BIGINT NOT NULL` (FK: `trip_members.id`)
   - `amount DECIMAL(12, 2) NOT NULL`
   - `created_at TIMESTAMP`
   - *Unique Constraint*: `uk_expense_member (expense_id, member_id)`

6. **`trip_settlement_payments`**:
   - `id BIGINT AUTO_INCREMENT PRIMARY KEY`
   - `trip_id BIGINT NOT NULL` (FK: `trips.id`)
   - `from_member_id BIGINT NOT NULL` (Payer FK: `trip_members.id`)
   - `to_member_id BIGINT NOT NULL` (Receiver FK: `trip_members.id`)
   - `amount DECIMAL(12, 2) NOT NULL`
   - `payment_date DATE NOT NULL`
   - `note VARCHAR(255)`
   - `status VARCHAR(20) DEFAULT 'COMPLETED'`
   - `created_by_user_id BIGINT NOT NULL`
   - `created_at TIMESTAMP`

7. **`trip_invitations`**:
   - `id BIGINT AUTO_INCREMENT PRIMARY KEY`
   - `trip_id BIGINT NOT NULL` (FK: `trips.id`)
   - `token VARCHAR(64) NOT NULL UNIQUE` (Secure UUID)
   - `invited_email VARCHAR(150)`
   - `status VARCHAR(20) DEFAULT 'PENDING'` (`PENDING`, `ACCEPTED`, `DECLINED`, `EXPIRED`)
   - `expires_at TIMESTAMP NOT NULL`
   - `created_by_user_id BIGINT NOT NULL`
   - `created_at TIMESTAMP`

---

## 3. Security, Roles & Authorization

### 3.1 Trip Security Service (`TripSecurityService`)
All trip operations verify user authentication using the existing `AuthenticatedUserProvider`:
- Resolves the logged-in user's database `User` entity (`users.id`).
- Verifies that the user is an **ACTIVE** member of the targeted trip.
- Non-members attempting to access or modify a trip receive an immediate `403 Forbidden` (`TripAccessDeniedException`).

### 3.2 Roles & Permissions
- **OWNER**:
  - The creator of the trip automatically becomes an `OWNER`.
  - Can edit trip details, mark completed, or reopen.
  - Can invite new members and generate invite links.
  - Can edit any expense and manage custom categories.
  - Can safely remove members (only if the member has no recorded expenses, splits, or payments).
- **MEMBER**:
  - Can record expenses and settlements.
  - Can view all trip expenses, category breakdowns, and settlements.
  - Can edit or delete their own created expenses.
- **Read-Only on Completed Trips**:
  - When `trip.status == COMPLETED`, financial mutations (adding/editing expenses or recording payments) are blocked with a `400 Validation Error` until an `OWNER` explicitly reopens the trip.

---

## 4. Flexible Cost Splitting Engine

The splitting engine (`TripSplitService`) satisfies two fundamental requirements:
1. **Any Subset Participation**: An expense does not have to be shared by all trip members. Any non-empty subset can be chosen (e.g., 1 person, 2 people, 3 people, or all members).
2. **Payer Independence**: The payer does not have to be a participant in the expense (e.g., Rahim pays ৳1,200 for a lunch shared only between Karim and Jamal).

### 4.1 Penny Remainder Distribution (Equal Splits)
When an amount cannot be evenly divided by the number of participants, rounding remainders are distributed 1 cent (৳0.01) at a time to the earliest participants so that:
$$\sum \text{Split Amounts} = \text{Expense Amount}$$

*Example: ৳100.00 split among 3 members:*
- Base share: $\lfloor 100.00 / 3 \rfloor = ৳33.33$
- Remainder: $100.00 - (33.33 \times 3) = ৳0.01$
- Allocations: Member 1 = **৳33.34**, Member 2 = **৳33.33**, Member 3 = **৳33.33**
- Sum = ৳100.00 exactly.

### 4.2 Custom Splits
Allows explicit allocation amounts per participant. Validates that:
$$\sum \text{Custom Amounts} = \text{Expense Total}$$

---

## 5. Settlement Engine & Debt Simplification

The settlement engine (`TripSettlementService`) calculates member financial standing and produces a simplified reimbursement plan.

### 5.1 Balance Calculation
For each active member $m$:
$$\text{Net Balance}_m = \text{Total Paid}_m - \text{Total Share}_m + \text{Settlements Sent}_m - \text{Settlements Received}_m$$

- **Positive Net Balance**: The member has overpaid and should **receive** money.
- **Negative Net Balance**: The member has underpaid and **owes** money.
- **Mathematical Invariant**:
$$\sum_{m \in \text{Members}} \text{Net Balance}_m = 0.00$$

### 5.2 Greedy Debt Simplification
Instead of having multiple circular debts between members, a greedy algorithm simplifies transactions:
1. Divide members into **Creditors** (Net $> 0$) and **Debtors** (Net $< 0$), sorted descending by magnitude.
2. In each iteration, match the largest debtor with the largest creditor.
3. Settle $S = \min(|\text{Debtor Balance}|, \text{Creditor Balance})$.
4. Record recommended transfer: `Debtor -> Creditor: ৳S`.
5. Update balances and repeat until all balances reach ৳0.00.

### 5.3 Recording Actual Payments
Members can execute recommended settlements (or custom partial reimbursements). Recording a settlement payment directly updates the ledger and adjusts the net balances.

---

## 6. Target Budget Tracking

- Each member may have an optional target budget (`target_budget`).
- If no target budget is set, it is stored as `NULL` (never converted to 0.00).
- Budget metrics:
  - $\text{Remaining} = \max(0, \text{Target Budget} - \text{Total Spent Share})$
  - $\text{Over Budget} = \max(0, \text{Total Spent Share} - \text{Target Budget})$
- Target budget is purely an individual planning indicator and does not influence debt settlement math.

---

## 7. REST API Reference for Web & Android

Base path: `/api/trips`

### 7.1 Trips API
| Method | Endpoint | Description |
|---|---|---|
| `GET` | `/api/trips` | List all trips accessible to authenticated user |
| `POST` | `/api/trips` | Create a new trip (creator auto-assigned as OWNER) |
| `GET` | `/api/trips/{id}` | Get trip details by ID |
| `PUT` | `/api/trips/{id}` | Update trip name, destination, dates, currency |
| `POST` | `/api/trips/{id}/complete` | Mark trip as COMPLETED (read-only) |
| `POST` | `/api/trips/{id}/reopen` | Reopen a COMPLETED trip |
| `DELETE` | `/api/trips/{id}` | Soft cancel / archive trip |

#### Request: Create Trip (`POST /api/trips`)
```json
{
  "name": "Sylhet Tour 2026",
  "description": "Annual road trip",
  "destination": "Sylhet, Bangladesh",
  "startDate": "2026-12-01",
  "endDate": "2026-12-05",
  "currencyCode": "BDT"
}
```

---

### 7.2 Members & Invitations API
| Method | Endpoint | Description |
|---|---|---|
| `GET` | `/api/trips/{id}/members` | List trip members with avatar info & target budgets |
| `POST` | `/api/trips/{id}/members` | Direct add member (by OWNER) |
| `PUT` | `/api/trips/{id}/members/{memberId}/budget` | Update member target budget |
| `DELETE` | `/api/trips/{id}/members/{memberId}` | Remove member (guarded against financial links) |
| `POST` | `/api/trips/{id}/members/invite` | Generate invitation token link |
| `GET` | `/api/trips/invitations/{token}` | Public/pre-login invitation preview |
| `POST` | `/api/trips/invitations/{token}/accept` | Accept invitation & join trip |
| `POST` | `/api/trips/invitations/{token}/decline` | Decline invitation |

#### Request: Generate Invitation (`POST /api/trips/{id}/members/invite`)
```json
{
  "email": "friend@example.com"
}
```

---

### 7.3 Expenses API
| Method | Endpoint | Description |
|---|---|---|
| `GET` | `/api/trips/{id}/expenses` | List trip expenses with split details (supports filters: `categoryId`, `paidByMemberId`, `startDate`, `endDate`) |
| `POST` | `/api/trips/{id}/expenses` | Record an expense with flexible member splits |
| `GET` | `/api/trips/{id}/expenses/{expenseId}` | Get a single expense |
| `PUT` | `/api/trips/{id}/expenses/{expenseId}` | Update expense & recalculate splits |
| `DELETE` | `/api/trips/{id}/expenses/{expenseId}` | Delete expense & clean up splits |

#### Request: Record Equal Expense (`POST /api/trips/{id}/expenses`)
```json
{
  "title": "Resort Cottage Booking",
  "amount": 12000.00,
  "categoryId": 3,
  "paidByMemberId": 1,
  "expenseDate": "2026-12-01",
  "splitType": "EQUAL",
  "participantMemberIds": [1, 2, 3, 4],
  "note": "Paid in full via bKash"
}
```

#### Request: Record Custom Split Expense (`POST /api/trips/{id}/expenses`)
```json
{
  "title": "Private Boat Rental",
  "amount": 5000.00,
  "categoryId": 2,
  "paidByMemberId": 1,
  "expenseDate": "2026-12-02",
  "splitType": "CUSTOM_AMOUNT",
  "customSplits": [
    { "memberId": 1, "amount": 2000.00 },
    { "memberId": 2, "amount": 1500.00 },
    { "memberId": 3, "amount": 1500.00 }
  ]
}
```

---

### 7.4 Settlements API
| Method | Endpoint | Description |
|---|---|---|
| `GET` | `/api/trips/{id}/settlements` | Get settlement overview: member balances, debt simplification recommendations, and payment history |
| `POST` | `/api/trips/{id}/settlements` | Record a settlement payment between two members |

#### Response: Settlement Overview (`GET /api/trips/{id}/settlements`)
```json
{
  "tripId": 1,
  "currencyCode": "BDT",
  "memberBalances": [
    {
      "memberId": 1,
      "displayName": "Rahim",
      "totalPaid": 1200.00,
      "totalShare": 300.00,
      "netBalance": 900.00,
      "status": "RECEIVES"
    },
    {
      "memberId": 2,
      "displayName": "Karim",
      "totalPaid": 0.00,
      "totalShare": 300.00,
      "netBalance": -300.00,
      "status": "OWES"
    }
  ],
  "recommendations": [
    {
      "fromMemberId": 2,
      "fromMemberName": "Karim",
      "toMemberId": 1,
      "toMemberName": "Rahim",
      "amount": 300.00
    }
  ],
  "recordedPayments": []
}
```

---

### 7.5 Summary Dashboard API
| Method | Endpoint | Description |
|---|---|---|
| `GET` | `/api/trips/{id}/summary` | Aggregated dashboard: total spending, participant counts, category breakdown, member spending vs target budget, recent expenses, and settlement status |

---

## 8. Frontend Features & Usage

### 8.1 Seamless Tab Switcher
- The top navigation bar now includes **Trip Manager** alongside **Expenses** and **Categories**.
- Clicking "Trip Manager" switches directly into the trip dashboard without a full page reload.

### 8.2 Trip Workspace
- **Overview & KPI Cards**: Total trip expenditure, active member count, and total transactions.
- **Participant Selector with Live Split Preview**:
  - Interactive multi-select chips for selecting participants.
  - "Select All" and "Clear Selection" buttons.
  - Dynamically calculates the per-person share in real-time as participants are toggled.
- **Budget Tracking**:
  - Visual progress bar showing total member share against target budget.
- **Settlement & Ledger Tab**:
  - Highlights members who owe and who should receive money.
  - Shows simplified settlement recommendations with a **"Record Settlement"** quick-action button that pre-fills the settlement dialog.
- **Invitations Dialog**:
  - Displays instant shareable URLs (`?trip_invite=<token>`).
  - Automatic banner appears on the login screen if an unauthenticated user opens an invite link.

---

## 9. Verification & Test Suite

The test suite covers both unit testing of mathematical invariants and end-to-end MockMvc REST integration:

1. **`TripSplitServiceTest`**:
   - Equal splits for 1, 2, 3, and 4 members (Scenarios A, B, C, D).
   - Penny remainder distribution (e.g. ৳100 / 3 = ৳33.34, ৳33.33, ৳33.33).
   - Custom split validation and sum mismatch rejection.
   - Zero participant rejection.
2. **`TripSettlementServiceTest`**:
   - Zero-sum net balance invariant verification ($\sum \text{Net} = 0.00$).
   - Multi-party debt simplification matching.
   - Settlement recording and balance reduction.
3. **`TripIntegrationTests`**:
   - Trip creation, member retrieval, and category seeding.
   - Expense creation with multi-participant splits.
   - Forbidden access verification for non-members (HTTP 403).
   - Safeguard preventing removal of members with financial history.

To run tests:
```bash
./mvnw clean test
```
All **45 tests** (30 existing + 15 Trip Manager tests) pass with 0 failures and 0 errors.

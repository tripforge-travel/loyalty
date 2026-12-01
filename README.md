# loyalty

Loyalty accounts for TripForge: points earned and redeemed, and tiers. Earns points when a booking
is confirmed, takes them back when it is cancelled, publishes every change, and answers tier lookups
for `pricing`. Owned by the Customer team; runs in `tripforge-customer`. Java 17, Spring Boot 3.3.5.

## API

| Method | Path | |
|---|---|---|
| `GET` | `/accounts/{customerId}` | Balance, lifetime points, tier, next tier and points to it, recent transactions. A customer with no activity gets a zero-point account in the base tier (every customer is a member). |
| `POST` | `/accounts/{customerId}/earn` | Body `{points}` or `{amount}` (converted at the earn rate), optional `bookingId`, `reference`, `description`. A repeat with the same `reference` is a no-op. |
| `POST` | `/accounts/{customerId}/redeem` | Body `{points, reference?, description?}`. `409` if the balance is too low. |
| `GET` | `/tiers/{customerId}` | `{customerId, tier, discountPercent}` for pricing's tier discount. Unknown customers get the base tier (0%). |

## Rules

- Points: `floor(booking total x loyalty.earn.points-per-currency-unit)`, in the booking's currency.
- Tier: by lifetime points (earned minus reversed; redemptions do not lower it), from `loyalty.tiers`
  (default BLUE 0 / SILVER 10,000 / GOLD 50,000 / PLATINUM 150,000 with 0 / 2 / 5 / 10 % discount).
- Every change locks the account row and is recorded in `points_transaction` with a unique reference
  (`booking:<id>:earn`, `booking:<id>:reversal`, or the caller's), so each is applied once.
- A reversal takes back exactly what the booking earned; the balance can go negative if the points
  were already spent.

## Events

| Topic | | |
|---|---|---|
| `booking.confirmed` | consumed (group `loyalty`) | earn; fields `bookingId`, `customerId`, `totalAmount` (or `total`/`amount`) |
| `booking.cancelled` | consumed | reverse that booking's earn, if any |
| `loyalty.points-changed` | published after commit, key = customerId | `{eventId, customerId, reason (EARN/REDEEM/REVERSAL), delta, balance, lifetimePoints, tier, previousTier, bookingId, reference, occurredAt}` (JSON, no type headers) |

## Data

PostgreSQL, Flyway migrations in `src/main/resources/db/migration`: `loyalty_account`, `points_transaction`.

## Configuration

| Key / env | Default | |
|---|---|---|
| `DB_HOST`, `DB_PORT`, `DB_NAME` | `localhost`, `5432`, `loyalty` | perf: `loyalty_perf`. |
| `DB_USERNAME`, `DB_PASSWORD` | | Secret `tripforge/<env>/loyalty/db`. |
| `KAFKA_BOOTSTRAP` | `localhost:9092` | Set by the platform. |
| `loyalty.earn.points-per-currency-unit` | `1` | |
| `loyalty.tiers[]` | see above | `name`, `min-points`, `discount-percent`. |
| `loyalty.recent-transactions` | `10` | Shown on the account. |

## Build and deploy

`mvn -B -ntp verify` (JDK 17) builds `target/app.jar`. Deployed with the platform chart and
`deploy/values*.yaml`. Actuator: `health` (liveness/readiness), `info`, `env`, `prometheus`.

# Softlend Backend — Customer Credit Profile & Loan Offer Management API

A REST API for customer creation, credit profile management, improvement-action
tracking, and score-gated loan offer management.

**Stack:** Java 17, Spring Boot 3.2 (Spring Web, Spring Data JPA, Bean Validation), MySQL 8.

## Project structure

```
softlend-backend/
├── migrations/001_init.sql        # schema (run once, before starting the app)
├── postman/Softlend.postman_collection.json
├── pom.xml
├── .env.example
└── src/main/java/com/softlend/backend/
    ├── BackendApplication.java
    ├── config/LoggingFilter.java       # request logging middleware (bonus)
    ├── entity/                         # Customer, CreditGap, Offer + enum converters
    ├── repository/                     # Spring Data JPA repositories
    ├── dto/                            # request/response shapes
    ├── service/                        # business logic: validation, score-gating, EMI
    ├── controller/                     # thin HTTP layer
    └── exception/                      # ApiException + GlobalExceptionHandler
```

Layering is deliberate: controllers only translate HTTP <-> DTOs, all business rules
(validation, score-gating, status transitions) live in the service layer, and every
error funnels through one `GlobalExceptionHandler` so the `{ "error", "code" }`
contract is enforced in exactly one place instead of being duplicated per endpoint.

## Setup

### 1. Prerequisites
- Java 17+
- Maven 3.8+
- MySQL 8 running locally (or reachable)

### 2. Create the database and run the migrations
```bash
mysql -u root -p -e "CREATE DATABASE softlend;"
mysql -u root -p softlend < migrations/001_init.sql
mysql -u root -p softlend < migrations/002_perf_indexes.sql
```

### 3. Configure environment
```bash
cp .env.example .env
# edit .env with your MySQL credentials
```
`.env` is loaded automatically at startup (via `spring-dotenv`). Alternatively, export
the same variables as real environment variables, or override `application.yml`
directly — no credentials or ports are hardcoded anywhere in source.

Variables used: `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `SERVER_PORT` (defaults to `8080`),
plus Tomcat thread-pool and rate-limit tuning vars — see `.env.example` for the full list
and the "System design & performance" section below for why each one exists.

### 4. Build & run
```bash
mvn clean package
java -jar target/backend.jar
# or, for local dev:
mvn spring-boot:run
```

The API is now available at `http://localhost:8080`.

### 5. Postman
Import `postman/Softlend.postman_collection.json` into Postman. It defines a
`baseUrl` collection variable (defaults to `http://localhost:8080`) plus
`customerId` / `gapId` / `offerId` variables you can update after creating real
records. Every endpoint has at least one success and one failure request.

A realistic walkthrough:
1. `POST /customers` → note the returned `id`.
2. `POST /customers/:id/credit-score` with a score below 700.
3. `POST /customers/:id/credit-gaps` once or twice.
4. `GET /customers/:id/credit-profile` → see `potential_score` reflect open gaps.
5. `POST /customers/:id/offers` with `min_score_required: 700` → it'll show as locked.
6. `PATCH /offers/:id/status` to `active` → fails with `OFFER_LOCKED` (422).
7. `POST /customers/:id/credit-score` again with a score ≥ 700.
8. Retry step 6 → succeeds. Then `disbursed`.
9. `GET /offers/:id/emi` for the EMI breakdown.

## Design decisions worth knowing for a walkthrough/interview

- **Schema ownership**: `spring.jpa.hibernate.ddl-auto=none`. Hibernate never creates
  or alters tables — `migrations/001_init.sql` is the single source of truth, runnable
  as one command, as the spec asks for.
- **Enum mapping**: `impact`, `status` columns are MySQL `ENUM` with lowercase values
  (`high`/`medium`/`low`, `open`/`resolved`, `pending`/`active`/`disbursed`). Java enums
  use `AttributeConverter` implementations so `ImpactLevel.HIGH` persists as `'high'`
  rather than relying on Hibernate's default (which would write `'HIGH'` and break the
  DB-level `ENUM` constraint).
- **JSON casing**: Java fields are camelCase by convention; the API contract in the
  spec uses snake_case (`cibil_score`, `score_fetched_at`, ...). Rather than annotate
  every field with `@JsonProperty`, Jackson is configured globally
  (`spring.jackson.property-naming-strategy: SNAKE_CASE`) so this is handled in one
  place.
- **Score-gating logic** (`OfferService`):
  - `locked = customer.cibil_score == null || customer.cibil_score < offer.min_score_required`.
    A customer with no score on file yet is treated as locked rather than silently
    unlocked.
  - `score_gap = max(min_score_required - cibil_score, 0)`.
  - Status transitions are restricted to `pending → active → disbursed` via
    `OfferStatus.canTransitionTo(...)` — no skipping stages, no going backwards.
  - Moving to `active` re-checks the lock at transition time (not just at offer
    creation time), since the customer's score may have improved since the offer
    was created. This matches the spec's framing: "the backend enforces this — it
    does not serve a locked offer just because the customer asked for it."
- **Error contract**: every error response is `{ "error": "...", "code": "SNAKE_CASE_CODE" }`,
  enforced by one `@RestControllerAdvice`. Codes used: `INVALID_MOBILE`, `INVALID_PAN`,
  `MOBILE_ALREADY_EXISTS`, `CUSTOMER_NOT_FOUND`, `INVALID_SCORE`, `INVALID_IMPACT`,
  `GAP_NOT_FOUND`, `OFFER_NOT_FOUND`, `INVALID_STATUS`, `INVALID_TRANSITION`,
  `OFFER_LOCKED`, `VALIDATION_ERROR`, `INVALID_REQUEST_BODY`, `INVALID_PARAMETER`,
  `INTERNAL_ERROR`.
- **EMI calculation**: pure function in `EmiCalculator`, no DB write, implements
  `EMI = [P × r × (1+r)^n] / [(1+r)^n - 1]` with `r = annual_rate / 12 / 100`. Handles
  the 0%-interest edge case (straight-line division) so it doesn't divide by zero.

## Bonus features implemented

- `GET /customers/:id/improvement-summary` — resolved gap count, total score points
  recovered, and remaining potential gain from open gaps.
- Request-level logging middleware (`LoggingFilter`), logging every request as
  `[2024-01-15 10:32:01] POST /customers 201 12ms`.
- Token-bucket rate limiting (`RateLimitFilter` + `InMemoryRateLimiter`), per-client,
  fully configurable via env vars, with a documented path to a Redis-backed
  implementation for multi-instance deployments. Details below.

## System design & performance

### Rate limiting

**Algorithm: token bucket, one bucket per client.** Each client (by default,
identified by IP — see `RATE_LIMIT_KEY_STRATEGY`) gets a bucket holding up to
`RATE_LIMIT_CAPACITY` tokens. Each request consumes one token; tokens refill
at `RATE_LIMIT_REFILL_TOKENS` per `RATE_LIMIT_REFILL_PERIOD_SECONDS`. This
allows short legitimate bursts (e.g. a Postman collection run) while still
capping sustained throughput per client — a fixed-window counter would either
reject bursts that are actually fine, or let a client double their real rate
by timing requests across a window boundary.

**Where it runs:** `RateLimitFilter` is a servlet filter ordered to run
*before* everything else, including `LoggingFilter`. An over-limit request
gets rejected with a map lookup and a CAS operation — it never reaches
validation, a service method, or a database connection. That matters for two
reasons: it protects the DB pool from being exhausted by abusive traffic, and
it means the cost of *rejecting* a request stays flat no matter how loaded
the rest of the system is.

**Why it's implemented lock-free (`TokenBucket`):** a `synchronized` method
would serialize every request through one client's bucket, turning a hot
client into a bottleneck under concurrency. The CAS retry loop here lets
independent requests for the same client race without blocking each other —
contention costs a few retried CAS attempts, never a parked thread.

**Scaling the rate limiter past one instance.** `InMemoryRateLimiter` is
correct and fast for a single instance, but doesn't share state across
instances — if this service runs on N nodes behind a load balancer with no
sticky sessions, the *effective* limit becomes N × the per-node limit. That's
a known, explicit trade-off, not an oversight, and the fix doesn't touch any
calling code: everything depends on the `RateLimiter` interface, not the
in-memory class directly. The swap-in replacement for multi-instance
deployments is a Redis-backed limiter using an atomic Lua script (`INCR` +
`EXPIRE`, or a Lua port of the same token-bucket math) so the check-and-decrement
stays atomic across instances:

```lua
-- simplified sliding-window-via-Redis sketch
local tokens = tonumber(redis.call('GET', KEYS[1]) or capacity)
if tokens > 0 then
  redis.call('DECR', KEYS[1])
  return 1
else
  return 0
end
```

That's a real architectural change (new dependency, network round trip per
check), so it's documented rather than built speculatively into an
assignment-scoped repo — the point is the interface boundary already makes
that swap a one-class change, not a rewrite.

### Latency

A few honest caveats before the specifics: the "12ms" in the spec's bonus
logging example is illustrative, not a contractual SLA, and total response
time is dominated by things outside the JVM's control — network RTT to
whatever's calling the API, and the round trip to MySQL. What's actually in
this codebase's control is keeping the *in-process* work (auth/rate-limit
check, validation, business logic, serialization) to sub-millisecond, and
not wasting time on avoidable per-request overhead. That's what the changes
below target:

- **Prepared statement caching** (`cachePrepStmts=true`, `useServerPrepStmts=true`
  in the JDBC URL): without this, the driver re-sends and the server
  re-parses the same handful of SQL statements on every single request.
  Caching them is one of the most consistently measurable JDBC latency wins
  there is, and it costs nothing to enable.
- **Warm connection pool** (`minimum-idle: 3`): requests don't pay for TCP +
  TLS + MySQL auth handshake setup if a connection is already sitting idle
  and ready.
- **Composite index matching the actual query** (`migrations/002_perf_indexes.sql`):
  `findByCustomerIdOrderByCreatedAtDesc` filters by `customer_id` *and* sorts
  by `created_at`. The original single-column index on `customer_id` finds
  the right rows but still forces a separate sort step; `(customer_id, created_at DESC)`
  lets MySQL read rows already in the needed order.
- **`open-in-view: false` + `@Transactional(readOnly = true)`** on read
  endpoints (already in the codebase before this round of changes): avoids
  Hibernate's dirty-checking overhead on reads, and avoids holding a DB
  connection open for the entire view-rendering phase.
- **Tomcat thread pool sized for the expected concurrency** (`TOMCAT_MAX_THREADS`,
  `accept-count`): the default Tomcat config is conservative; under real
  concurrent load, an undersized thread pool shows up as queuing latency that
  has nothing to do with how fast any single request actually executes.
- **Response compression with a size floor** (`min-response-size: 1024`):
  gzip has a fixed CPU cost, so unconditionally compressing tiny JSON
  responses (most of this API's payloads) would *add* latency for no
  benefit. The 1KB floor means it only engages for genuinely large
  responses, like a credit profile with many gaps.

If you need to validate any of this empirically rather than take the
reasoning on faith: run the app, hit an endpoint a few hundred times with
`ab` or `hey`, and read the `Xms` value `LoggingFilter` already logs per
request — that's real measured in-process time, not a guess.

## Notes on scope
## Production Considerations, Performance & Future Scope

### Cold Start vs Warm Requests

The first request after application startup is expected to take longer than subsequent requests. During startup, Spring Boot initializes the application context, Hibernate loads metadata, the connection pool establishes database connections, and the JVM performs JIT compilation.

Observed behavior during testing:

| Scenario             | Typical Response Time |
| -------------------- | --------------------- |
| Cold-start request   | 100ms–800ms           |
| Warm CRUD requests   | 10ms–30ms             |
| Read-heavy endpoints | 10ms–25ms             |
| Validation failures  | 10ms–30ms             |

Once the application is warm, most endpoints consistently execute within a few milliseconds of application processing time.

---

### Performance Optimizations Implemented

The application includes several optimizations to reduce latency and improve throughput:

* HikariCP connection pooling with warm idle connections.
* JDBC prepared statement caching.
* Composite indexes aligned with application query patterns.
* Read-only transactions on query endpoints.
* Response compression for larger payloads.
* Tomcat thread-pool tuning for concurrent workloads.
* Request-level logging for latency measurement.
* Global exception handling to avoid duplicated error logic.

These optimizations target the most common bottlenecks in Spring Boot applications: database access, connection establishment, SQL parsing, and request queuing.

---

### Rate Limiting

The API implements a token-bucket rate limiter to protect the application from abusive traffic and accidental overload.

Key characteristics:

* Configurable capacity and refill rate through environment variables.
* Per-client buckets based on IP address (or API key if configured).
* Requests exceeding the configured limit receive HTTP 429 (Too Many Requests).
* Enforcement occurs before validation, business logic, or database access.
* Protects database connections and application threads from being exhausted by excessive traffic.

The current implementation uses an in-memory limiter optimized for a single application instance.

---

### Thread Pool Configuration

Tomcat thread-pool parameters are configurable through environment variables:

```properties
TOMCAT_MAX_THREADS=200
TOMCAT_MIN_SPARE_THREADS=20
TOMCAT_ACCEPT_COUNT=100
TOMCAT_MAX_CONNECTIONS=8192
```

Purpose of each setting:

* **maxThreads** – maximum number of concurrent requests processed by a single instance.
* **minSpareThreads** – keeps worker threads pre-created for sudden traffic spikes.
* **acceptCount** – queue size for requests waiting on busy worker threads.
* **maxConnections** – maximum number of open TCP connections.

These settings improve throughput and reduce queuing latency during concurrent workloads.

---

### Real-World Production Relevance

The concepts implemented in this project mirror patterns commonly used in banking systems, fintech platforms, e-commerce applications, and payment gateways.

In a large-scale production environment:

```text
Users
   |
Load Balancer
   |
-------------------------
|         |            |
App-1    App-2       App-3
   |
Redis Cache
   |
Database Cluster
```

Traffic is distributed across multiple application instances while caching, connection pooling, and rate limiting protect backend resources.

For example, during an Amazon-style midnight sale:

* Auto-scaling increases the number of application instances before peak traffic.
* Load balancers distribute requests across servers.
* Redis caches frequently accessed data.
* Queues (Kafka/SQS) absorb traffic spikes.
* Rate limiting protects against abuse and bot traffic.

The thread-pool tuning and rate-limiting strategies implemented here follow the same architectural principles used in production systems, scaled appropriately for the scope of this assignment.

---

## Future Scope

The current implementation is intentionally focused on correctness, maintainability, and performance for the assignment requirements. For a production-scale deployment, the following enhancements would be valuable:

### Security

* Spring Security integration.
* JWT authentication and authorization.
* Role-based access control (RBAC).
* API key management.
* OAuth2/OpenID Connect support.

### Scalability

* Redis-backed distributed rate limiting.
* Horizontal scaling across multiple application instances.
* Distributed caching with Redis.
* Read replicas for database scaling.
* Containerization using Docker and Kubernetes.

### Reliability

* Circuit breakers using Resilience4j.
* Retry mechanisms for transient failures.
* Health checks and readiness probes.
* Graceful shutdown handling.
* Automated backup and recovery procedures.

### Observability

* Prometheus metrics collection.
* Grafana dashboards.
* Distributed tracing using OpenTelemetry.
* Centralized log aggregation with ELK/OpenSearch.

### Business Enhancements

* Loan eligibility prediction using machine learning.
* Automated credit improvement recommendations.
* Customer notification service (SMS/Email).
* Audit trail and compliance reporting.
* Offer recommendation engine.

### Performance

* Redis caching for frequently accessed credit profiles.
* Asynchronous processing using Kafka/RabbitMQ.
* Database partitioning for large datasets.
* Query performance monitoring and tuning.

These improvements would allow the application to evolve from an assignment-grade backend into a production-ready financial services platform capable of supporting significantly larger traffic volumes and operational requirements.


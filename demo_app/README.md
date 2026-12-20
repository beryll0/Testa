# testa-demo-orders

A small **order management REST API** with no frontend. This is not Testa itself: it is the
**system under test** whose JUnit tests Testa links to requirements and runs through the test runner.

- Java 21, Spring Boot 4.2, Spring Web MVC, Spring Data JPA, H2 (in-memory)
- JUnit 6 (Jupiter API, same `@Test` / `@Tag` model as JUnit 5), AssertJ, Mockito, MockMvc
- No real payment, e-mail, OAuth or external services. Tests need no browser or network.

## Quick start

All you need is JDK 21 or newer (Java 25 works too). No Maven install is needed; use the bundled
Maven Wrapper:

- macOS / Linux: `./mvnw ...`
- Windows cmd: `mvnw.cmd ...`
- Windows PowerShell: `.\mvnw.cmd ...`, and quote `-D` arguments, e.g. `.\mvnw.cmd test "-Dgroups=DEMO-ORD-001"`.
  In PowerShell use `curl.exe` instead of `curl`.

The first run downloads Maven and the dependencies, which can take a few minutes.

```bash
./mvnw spring-boot:run            # http://localhost:8080
# or
./mvnw package -DskipTests && java -jar target/testa-demo-orders-0.1.0-SNAPSHOT.jar
```

Three fixed products are loaded at startup:

| id | name                | price   | stock |
|----|---------------------|---------|-------|
| 1  | Mechanical Keyboard | 749.90  | 10    |
| 2  | Wireless Mouse      | 249.50  | 25    |
| 3  | 27" Monitor         | 4999.00 | 5     |

Data lives in memory and is back to this initial state after every restart.

## API

| Method | Path | Description | Success | Errors |
|--------|------|-------------|---------|--------|
| GET  | `/api/v1/products` | Products and stock | 200 | |
| GET  | `/api/v1/products/{id}` | Single product | 200 | 404 `PRODUCT_NOT_FOUND` |
| POST | `/api/v1/orders` | Create order, decrease stock | 201 + `Location` | 400 `VALIDATION_FAILED`, `DUPLICATE_PRODUCT`, `MALFORMED_REQUEST` · 404 `PRODUCT_NOT_FOUND` · 409 `INSUFFICIENT_STOCK` |
| GET  | `/api/v1/orders/{id}` | Items, total and status | 200 | 404 `ORDER_NOT_FOUND` |
| POST | `/api/v1/orders/{id}/pay` | Simulate payment: PENDING → PAID | 200 | 404 · 409 `INVALID_STATUS_TRANSITION` |
| POST | `/api/v1/orders/{id}/ship` | PAID → SHIPPED | 200 | 404 · 409 `INVALID_STATUS_TRANSITION` |
| POST | `/api/v1/orders/{id}/cancel` | PENDING/PAID → CANCELLED, stock restored | 200 | 404 · 409 `INVALID_STATUS_TRANSITION` |

### Status transitions

```
PENDING ──pay──► PAID ──ship──► SHIPPED
   │               │
   └────cancel─────┴──► CANCELLED     (stock is restored)
```

SHIPPED and CANCELLED are final. An invalid transition returns `409 Conflict` and leaves the order unchanged.

### Examples

```bash
curl -s localhost:8080/api/v1/products

curl -s -X POST localhost:8080/api/v1/orders -H 'Content-Type: application/json' \
  -d '{"items":[{"productId":1,"quantity":2},{"productId":2,"quantity":1}]}'
# {"id":1,"status":"PENDING","items":[...],"totalAmount":"1749.30",...}

curl -s -X POST localhost:8080/api/v1/orders/1/pay
curl -s -X POST localhost:8080/api/v1/orders/1/ship
```

Every error has the same body:

```json
{"timestamp":"...","status":409,"code":"INVALID_STATUS_TRANSITION",
 "message":"Cannot change order status from PENDING to SHIPPED.",
 "path":"/api/v1/orders/1/ship","details":[]}
```

### Design rules

- **Money:** `BigDecimal` with 2 decimals, `DECIMAL(12,2)` in the database. Amounts are returned as JSON
  **strings** (`"749.90"`) so clients never round through floating point either.
- **Atomicity:** Order creation validates every item first, then decreases stock, all in one transaction.
  A failed request leaves no stock or order change behind. Stock rows are locked during the operation.
- A product may appear only once per order (`DUPLICATE_PRODUCT`); combine quantities into one item.
- Order items keep the product name and unit price as they were at order time.
- Optional: `demo.reset-endpoint.enabled=true` enables `POST /api/v1/test-support/reset`, which resets the data
  when tests are run from outside against a running server. It is disabled by default.

## Tests

```bash
./mvnw test                       # all tests (unit + API + catalog check)
./mvnw test -Dgroups=unit         # unit tests only
./mvnw test -Dgroups=api          # API/integration tests only
./mvnw test -Dgroups=FR-02        # every scenario linked to one requirement
```

| Type | Classes | What it checks |
|------|---------|----------------|
| Unit (`@Tag("unit")`) | `OrderStatusTest`, `OrderTest`, `ProductTest`, `OrderServiceTest` | Transition matrix, total calculation, stock rules; no Spring, no DB |
| API (`@Tag("api")`) | `ProductCatalogApiTest`, `OrderCreationApiTest`, `OrderLifecycleApiTest`, `OrderApiEdgeCaseTest` | Application context starts in the test environment; real HTTP layer (MockMvc) + JPA + H2 |
| Catalog (`@Tag("catalog")`) | `TestCatalogConsistencyTest` | Catalog and code `@Tag`s match one-to-one |

**Independence:** Every API test deletes all orders and restores the default products in `@BeforeEach`.
No test depends on another test's data or on execution order.

## automationKey catalog

Each Testa scenario maps to exactly **one** JUnit test method. The method carries `@Tag("<automationKey>")`
and its class carries `@Tag("<requirementCode>")`. The display name (`@DisplayName`) may change; the key never does.

| automationKey | Requirement | Scenario | Test |
|---------------|-------------|----------|------|
| `DEMO-CAT-001` | FR-01 Product catalog | The product list contains the expected product fields | `ProductCatalogApiTest#productListContainsExpectedFields` |
| `DEMO-CAT-002` | FR-01 Product catalog | A non-existent product id returns 404 | `ProductCatalogApiTest#unknownProductReturns404` |
| `DEMO-ORD-001` | FR-02 Order creation and stock control | An order with a valid product and quantity is created and its total is calculated correctly | `OrderCreationApiTest#createsOrderWithCorrectTotal` |
| `DEMO-ORD-002` | FR-02 | A zero or negative quantity is rejected | `OrderCreationApiTest#rejectsZeroOrNegativeQuantity` |
| `DEMO-ORD-003` | FR-02 | Insufficient stock rejects the request and no order is created | `OrderCreationApiTest#rejectsWhenStockIsInsufficient` |
| `DEMO-ORD-004` | FR-02 | After an order is created, product stock decreases by the ordered quantity | `OrderCreationApiTest#decreasesStockByOrderedQuantity` |
| `DEMO-LIFE-001` | FR-03 Order status transitions and cancellation | A pending order is paid successfully and its status becomes PAID | `OrderLifecycleApiTest#pendingOrderCanBePaid` |
| `DEMO-LIFE-002` | FR-03 | A paid order can be shipped and its status becomes SHIPPED | `OrderLifecycleApiTest#paidOrderCanBeShipped` |
| `DEMO-LIFE-003` | FR-03 | Shipping an unpaid order is rejected and its status does not change | `OrderLifecycleApiTest#unpaidOrderCannotBeShipped` |
| `DEMO-LIFE-004` | FR-03 | A pending order is cancelled; status becomes CANCELLED and stock is restored | `OrderLifecycleApiTest#pendingOrderCancelRestoresStock` |

The same data is machine-readable in
[`src/test/resources/testa/test-catalog.json`](src/test/resources/testa/test-catalog.json)
(`automationKey`, `requirementCode`, `title`, `type`, `testClass`, `testMethod`). Testa can sync its catalog from
this file; the requirement link comes from `requirementCode`, never guessed from the test name.
`TestCatalogConsistencyTest` catches drift between file and code: a duplicate key, a `DEMO-` tag missing from
the catalog, a catalog entry without a tagged method, or a wrong requirement tag all fail the build.

**Adding a scenario:** write the test method, add `@Tag("DEMO-...")`, check the class's requirement tag,
add the entry to `test-catalog.json`, and update this table.

## Running a single automationKey

```bash
# Plain Maven
./mvnw test -Dgroups=DEMO-ORD-001

# Several keys (JUnit tag expression, "|" = or)
./mvnw test -Dgroups='DEMO-LIFE-001|DEMO-LIFE-002'

# Recommended for the runner: key validation + unknown-key reporting
scripts/run-tests.sh DEMO-ORD-001
scripts/run-tests.sh DEMO-LIFE-001 DEMO-LIFE-002
```

The catalog check and unit tests carry no `DEMO-` tag, so this filter runs only the requested scenario.

`scripts/run-tests.sh`:

1. Validates every key against `^DEMO-[A-Z]+-[0-9]{3}$`. Anything else (e.g. `DEMO-ORD-001|unit`) is rejected
   with exit code **2** before anything runs, so no arbitrary tag expression or command gets through.
2. Deletes old reports and runs `./mvnw test -Dgroups=<keys> -Dtesta.keys=<keys>`.
3. Exit code: **0** all passed, **1** a failed/errored test or an unknown key, **2** invalid usage.

## Reading the results

Every run produces two reports:

- **Standard JUnit XML:** `target/surefire-reports/TEST-*.xml`
- **Testa result contract:** `target/testa-results/results.json`

`results.json` is written by a JUnit Platform listener registered in the test code
(`src/test/java/dev/testa/demo/testa/TestaResultListener.java`). Only `DEMO-` tagged tests are reported:

```json
{
  "runStartedAt": "2026-12-19T15:40:24.287Z",
  "runFinishedAt": "2026-12-19T15:40:30.014Z",
  "requestedKeys": ["DEMO-LIFE-004", "DEMO-NOPE-999"],
  "summary": {"total": 2, "passed": 0, "failed": 1, "error": 1, "skipped": 0},
  "results": [
    {
      "automationKey": "DEMO-LIFE-004",
      "requirementCode": "FR-03",
      "status": "FAILED",
      "startedAt": "2026-12-19T15:40:29.183Z",
      "finishedAt": "2026-12-19T15:40:30.002Z",
      "durationMs": 819,
      "errorSummary": "AssertionFailedError: expected: 5 but was: 3",
      "displayName": "DEMO-LIFE-004: A pending order is cancelled; ...",
      "testClass": "dev.testa.demo.order.OrderLifecycleApiTest",
      "testMethod": "pendingOrderCancelRestoresStock"
    },
    {
      "automationKey": "DEMO-NOPE-999",
      "requirementCode": null,
      "status": "ERROR",
      "startedAt": "2026-12-19T15:40:30.014Z",
      "finishedAt": "2026-12-19T15:40:30.014Z",
      "durationMs": 0,
      "errorSummary": "Unknown automationKey: DEMO-NOPE-999 (not in testa/test-catalog.json). Only keys listed in the catalog can be run.",
      "displayName": null, "testClass": null, "testMethod": null
    }
  ]
}
```

Status mapping:

| status | When |
|--------|------|
| `PASSED` | The test finished successfully |
| `FAILED` | An assertion (`AssertionError`) failed: a business rule is broken |
| `ERROR` | A non-assertion exception (e.g. the application context failed to start), the test could not start, or the requested key is unknown / matched no test |
| `SKIPPED` | The test is disabled or an assumption (`assumeTrue`) was not met |

Times are UTC ISO-8601 with millisecond precision. Change the output path with the `testa.resultsFile` system
property: `./mvnw test -Dgroups=DEMO-ORD-001 -Dtesta.resultsFile=/tmp/run-42.json`.

## Agreement with the runner (proposal)

Suggested contract with whoever builds the runner:

| Topic | Proposal |
|-------|----------|
| Test discovery | Maven Surefire default: `*Test` classes under `src/test/java`. Key → method mapping lives in `test-catalog.json`. |
| Filtering | JUnit tag expression: `-Dgroups=KEY1\|KEY2`. The runner should not pass its input straight to Maven; use `scripts/run-tests.sh` or the same regex check. |
| Allowed keys | Only keys in `test-catalog.json`. An unknown key produces an `ERROR` result with an explanation. |
| Collecting results | `target/testa-results/results.json` (primary), `target/surefire-reports/*.xml` if needed. In the Testa backend's runner client, `testId` = `automationKey`. |
| Parallel runs | Use a separate working copy (or a different `testa.resultsFile`) per run; the in-memory DB keeps runs apart, but a shared `target/` folder would mix reports. |
| Run status | Maven exit code 0/1 reflects test results, 2 means an invalid request. If Maven/the JVM does not start at all, the runner should mark the run `error`. |

## Project layout

```
src/main/java/dev/testa/demo/
  product/   Product, ProductController, ProductService, ProductCatalogSeeder
  order/     Order, OrderItem, OrderStatus, OrderController, OrderService, DTOs
  common/    Money, ApiError, GlobalExceptionHandler, ApiException
  support/   DemoDataReset, startup seeding, optional reset endpoint
src/test/java/dev/testa/demo/
  product/, order/   unit and API tests
  catalog/           TestCatalogConsistencyTest
  testa/             TestaResultListener, TestCatalog
  support/           ApiTestBase (shared setup, data reset)
src/test/resources/testa/test-catalog.json
scripts/run-tests.sh
```

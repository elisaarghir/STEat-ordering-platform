# STEat - Ordering Server

STEat is a food ordering and delivery platform for a university campus, built by a team of five students at
Polytech Nice Sophia for two courses: Software Design (COO) and Middleware (PS7).

This repository is the **ordering server**, written in Java 21 with Maven, without any web framework. Customers
browse the restaurants and filter them, get dish recommendations, fill a cart, choose a delivery point and time
(within the restaurants' opening hours and kitchen capacity), validate and pay. Restaurant staff manage their dishes
and discounts. Paid orders are delivered by the delivery service, in the
[STEat-delivery-platform](https://github.com/elisaarghir/STEat-delivery-platform) repository (C#), which also
contains the gateway and the website. The server watches every delivery: it alerts the administrators when a
delivery is late or when too many deliveries fail, and it handles failed deliveries and refunds.

The project was designed with UML, developed from user stories, and tested with JUnit 5, Mockito and Cucumber
(46 test classes, 11 feature files), with JaCoCo for code coverage.

## Running

**The whole platform** (this server, the delivery service and the website) runs with Docker Compose, from the
[STEat-delivery-platform](https://github.com/elisaarghir/STEat-delivery-platform) repository: it contains a copy of
this server, so this repository is not needed. Follow its "How to run" section, then open `http://localhost:8080/`
(admin page: `http://localhost:8080/pages/admin/`).

**This server alone** (requires Java 21 and Maven):

| What | Command |
|---|---|
| Start the server (port 9001) | `mvn compile exec:java@server` |
| Run all the tests (JUnit and Cucumber) | `mvn test` |
| Tests and coverage report (`target/site/jacoco/index.html`) | `mvn verify` |

The HTTP routes are described in `openapi.json`, at the root of this repository.

### Part linked to the delivery service (PS7)
- The front end and external callers go through the gateway (8080): `/api/...` goes to STEat (9001), `/ps7/...` to the PS7 servers.
- STEat calls PS7 directly (not through the gateway): Core 8000 (`POST /delivery/request`, `POST /quotes/{id}/accept`)
  for the delivery times and the delivery request after the payment, Order 8003 (`GET /orders/{id}`, every 5 s) to follow each delivery.
- If PS7 does not answer: the delivery times return 502, and a paid order gets a `FAILED` delivery and is refunded.

## Persistence

STEat keeps its data in JSON files, in the `data/` folder (ignored by Git, choose another one with `-Dsteat.dataDir=<folder>`):

| File | Content |
|------|---------|
| `data/coo.json` | users, restaurants, dishes and paid orders (with their delivery id and status) |
| `data/draft-orders.json` | orders not paid yet |
| `data/alerts.json` | alerts sent to the administrators (A3*) |

## Architecture

- `server`: HTTP server without framework (`SteatHttpServer`) and one handler per route group in `httphandlers`
  (`/api/user`, `/api/catalog`, `/api/order`, `/api/delivery`, `/api/payment`, `/api/incident`, `/api/admin`).
- `app`: creates and wires all the services (`App`) and exposes them to the server (`Session`).
- `user`: users, students and restaurant staff (`UserManager`, `UserFactory`, `UserProfile`).
- `catalog`: restaurants, dishes and search filters (`CatalogService`, `Catalog`, `Restaurant`, `Dish`).
- `order`: order placement, validation and the saved orders (`OrderController`, `Order`, `OrderSaver`).
- `capacityPolicy`: opening hours and kitchen capacity of the restaurants, R5* (`CapacityPolicy`, `WorkloadCapacityPolicy`, `FixedSlotCapacityPolicy`).
- `payment`: simulated external payment service (`PaymentService`, `ExternalPaymentService`).
- `delivery`: delivery service interface and events (`DeliveryService`, `DeliveryEvent`, `DeliveryStatus`);
  `delivery/ps7` is the PS7 client (`HttpDeliveryService`, `Ps7Client`, `Ps7AddressMapper`).
- `monitoring`: delivery monitoring and administrator alerts, A3* (`DeliveryMonitor`, `DelayRule`, `FailureRateRule`, `AlertStore`);
  `monitoring/delivery` handles failed deliveries and refunds, D5* (`BadDeliveryMonitor`, `RefundPolicy`, `IncidentStrategy`).
- `recommendation`: AI dish recommendations with a local fallback, AI3* (`ResilientRecommendationStrategy`, `AIRecommendationStrategy`, `LocalFallbackStrategy`).
- `persistence`: JSON files of the data (`JsonDatabase`, `JsonFile`).
- `other`: shared records (`Location`, `ChangeListener`).

## Kanban
- [Open the public Kanban board](https://github.com/orgs/PNS-Conception/projects/124)

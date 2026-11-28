# STEat Project - Team C

## Members and Roles
- Théo HUYNH - Product Owner - R6*
- Bilel MAHDJOUB - Software Architect - D5*
- Elisa-Elena ARGHIR  - Quality Assurance A3*
- Ezedine BARATLI - Ops - AI3*
- Amine BOUROUINA- External Integration Manager - R5*


## Running locally

The whole system needs two repositories: this one (STEat, Java) and the PS7 delivery service
(C#, [SI4-PS7-team_C](https://github.com/PNS-Conception/SI4-PS7-team_C)), which also contains the gateway and the front end.

Requirements: Java 21 + Maven, .NET 8 SDK, Node.js + npm, Python 3, ActiveMQ Classic 5.19, an internet connection
(PS7 computes routes with OpenRouteService and JCDecaux).

Start in this order, one terminal each:

| # | What | Command | Port(s) |
|---|------|---------|---------|
| 1 | ActiveMQ (PS7 events) | `cd <activemq>\bin` then `.\activemq start` | 61616 (console 8161) |
| 2 | PS7 services, front end and gateway | in the PS7 repository: `py services.py start` | see below |
| 3 | STEat server (this repository) | `mvn compile exec:java@server` | 9001 |
| 4 | Open the application | `http://localhost:8080/` (admin page: `http://localhost:8080/pages/admin/`) | 8080 |

Step 2 starts, from the PS7 `Releases` folder: Core 8000 (delivery entry point for STEat), Quote 8001 (delivery quote),
Pricing 8002 (delivery price), Order 8003 (delivery jobs and their status), Itinerary 8004 (route, walk or JCDecaux bike),
Tracking 8005 (live position of the courier), Courier 8006 (couriers), Cache 8007 (cache for OpenRouteService and JCDecaux),
FileServer 8081 (front end) and the gateway 8080 (single entry point: `/api/...` → STEat 9001, `/ps7/...` → PS7, other paths → front end).
The PS7 servers send their events through ActiveMQ (61616).
`Releases` is not on Git: publish the servers the first time and after each `git pull` of PS7
(`dotnet publish` commands in the [PS7 README](https://github.com/PNS-Conception/SI4-PS7-team_C/blob/main/README.md), section "Publish the servers and gateway").
Stop them with `Ctrl+C` or `py services.py stop`.

### Part linked to PS7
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

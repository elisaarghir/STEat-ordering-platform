# Projet Steat - Team C

## Membres et Rôles
- Théo HUYNH - Product Owner - R6*
- Bilel MAHDJOUB - Software Architect - D5*
- Elisa-Elena ARGHIR  - Quality Assurance A3*
- Ezedine BARATLI - Ops - AI3*
- Amine BOUROUINA- External Integration Manager - R5*


## Mise en route locale
- Lancer les tests : `mvn clean package`
- Lancer le projet : `mvn compile exec:java`
- Demo HTTP server: `mvn compile exec:java@server` (port 9001).
  Start PS7 and ActiveMQ first: `server/DemoOrders` creates five orders for Alice and their
  PS7 deliveries, then populates `OrderSaver`. Internet access and Itinerary API keys are required.
  Restaurants and dishes come from `CatalogService`: Pasta Palace (R1), Burger Kung (R2)
  and Falafel (R3). Their coordinates come from `lyon.json`; the demo delivers to L1.
  Compatible deliveries are reused when only Java restarts; completed deliveries that need
  to become active again are recreated. One order is placed in each state at startup.
  A Java task then simulates the restaurant and courier movement every second,
  using absolute timestamps and PS7 route legs (segment durations and distances).
  Order history exposes these timestamps in `timing`. Failed deliveries remain frozen;
  arrivals are reported to PS7. The task stops with the HTTP server.
  `GET /api/order/history/{userId}` exposes order history with PS7 identifiers.
  To run only the APIs without populating demo data, add `-Dsteat.populate=false`.

## Architecture
- `app` (Cœur) : for everything about launching the app.
- `capacityPolicy` (Extensions) : R5* specification
- `catalog` : The catalog system
- `delivery` : the delivery system
- `monitoring` : The A3* and D5* specification
- `order`: The order system
- `other` : miscellaneous record files (like a location)
- `payment`: The payment system
- `recommendation` : The AI3* specification
- `user` : The user system


## Kanban
- [Accéder au tableau Kanban public](https://github.com/orgs/PNS-Conception/projects/124)

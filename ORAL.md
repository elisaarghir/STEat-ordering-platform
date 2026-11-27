# ORAL O2 — Team C

## Team
- Architecture: gateway :8080 → STEat order service (Java) :9001 → C# delivery service PS7 (Core :8000); data in JSON files (`data/coo.json`).
- Connection to the delivery service: `HttpDeliveryService` →  `Ps7Client` → `POST /delivery/request` and `POST /quotes/{id}/accept` (Core), then `GET /orders/{id}` every 5 s (Order) (timeout 60 s); no answer → the order stays paid, its delivery is `FAILED` (`DELIVERY_POINT_UNREACHABLE`) and it is refunded;

## Théo HUYNH — R6*
- My commits appear under the name(s) / address(es):
- Demo in 3 steps (what we will see on screen):
- What does not work or is simulated:
- (optional) 1 design choice I am proud of, 1 known limit:

## Bilel MAHDJOUB — D5*
- My commits appear under the name(s) / address(es):
- Demo in 3 steps (what we will see on screen):
- What does not work or is simulated:
- (optional) 1 design choice I am proud of, 1 known limit:

## Elisa-Elena ARGHIR — A3*
- My commits appear under the name(s) / address(es): Arghir Elisa-Elena <arghirelisaelena@gmail.com>
- Demo in 3 steps (what we will see on screen):
  1. The admin page shows the history: 9 deliveries, 2 failed → no alert yet.
  2. Postman: one more failed delivery (courier reports "client not found" to PS7) → 30 % > 20 % → `FAILURE_RATE` alert in the STEat log and on the admin page.
  3. Cucumber: major delay alert (20 min late) and isolation (if one part fails, the rest still works).
- What does not work or is simulated:
  - the major delay (> 15 min) is shown with Cucumber, live it needs a real wait;
- (optional) 1 design choice I am proud of, 1 known limit:
  - Choice: the monitoring is an isolated observer of the deliveries: if it or one alert channel fails, the rest keeps working.
  - Limit: the major delay that can not be shown live 

## Ezedine BARATLI — AI3*
- My commits appear under the name(s) / address(es):
- Demo in 3 steps (what we will see on screen):
- What does not work or is simulated:
- (optional) 1 design choice I am proud of, 1 known limit:

## Amine BOUROUINA — R5*
- My commits appear under the name(s) / address(es):
- Demo in 3 steps (what we will see on screen):
- What does not work or is simulated:
- (optional) 1 design choice I am proud of, 1 known limit:

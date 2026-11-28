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

Step 2 starts, from the PS7 `Releases` folder: Core 8000, Quote 8001, Pricing 8002, Order 8003, Itinerary 8004,
Tracking 8005, Courier 8006, Cache 8007, FileServer (front end) 8081 and the gateway 8080.
`Releases` is not on Git: publish the servers the first time and after each `git pull` of PS7
(`dotnet publish` commands in the [PS7 README](https://github.com/PNS-Conception/SI4-PS7-team_C/blob/main/README.md), section "Publish the servers and gateway").
Stop them with `Ctrl+C` or `py services.py stop`.

### Part linked to PS7
- The front end and external callers go through the gateway (8080): `/api/...` goes to STEat (9001), `/ps7/...` to the PS7 servers.
- STEat calls PS7 directly (not through the gateway): Core 8000 (`POST /delivery/request`, `POST /quotes/{id}/accept`)
  for the delivery times and the delivery request after the payment, Order 8003 (`GET /orders/{id}`, every 5 s) to follow each delivery.
- If PS7 does not answer: the delivery times return 502, and a paid order gets a `FAILED` delivery and is refunded.

## Architecture
- `app` (Core): for everything about launching the app.
- `capacityPolicy` (Extensions): R5* specification
- `catalog`: the catalog system
- `delivery`: the delivery system
- `monitoring`: the A3* and D5* specification
- `order`: the order system
- `other`: miscellaneous record files (like a location)
- `payment`: the payment system
- `recommendation`: the AI3* specification
- `user`: the user system


## Kanban
- [Open the public Kanban board](https://github.com/orgs/PNS-Conception/projects/124)

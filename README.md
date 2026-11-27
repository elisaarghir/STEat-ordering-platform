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
- HTTP server: `mvn compile exec:java@server` (port 9001).
  `GET /api/order/history/{userId}` exposes order history with PS7 delivery identifiers.
  Start PS7 to view routes on the map.

## Persistent JSON data

The HTTP server loads users, restaurants, dishes and paid orders from `data/coo.json`.
Draft orders and their HTTP identifiers are stored in `data/draft-orders.json`.
Both files are updated after changes, kept outside the frontend, and ignored by Git.
Use `-Dsteat.dataDir=C:/path/to/data` to choose another directory. Run one COO server per data directory.
The versioned JSON files in `src/main/resources/initial/` provide users, the catalog, and five
past orders with fixed dates and delivery IDs. The server loads them when `data/coo.json` does not exist.
Existing local data is loaded on restart.
The matching sample deliveries are included in PS7's initial Order data. To try the samples with an
existing setup, use fresh data directories in both projects.
Writes replace each file atomically; invalid JSON is reported without erasing the existing file.
Unit tests stay in memory unless persistence is explicitly enabled; the restart tests use temporary directories.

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

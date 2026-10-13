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
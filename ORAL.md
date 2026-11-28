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
- My commits appear under the name(s) / address(es): Bilel MAHDJOUB <bilel.mahdjoub@etu.unice.fr> and maybe bilhox <lodyvanwilderman@gmail.com>. (It seems my credentials conflicted, so commit got pushed by the school account, and authored by personal account)
- Demo in 3 steps (what we will see on screen):
  1. Front: Select Falafel restaurant -> Select 5 shawarmas -> checkout -> confirm. Check the statut.
  2. Postman: Make the delivery above fails by making a request, and check if the client have the required options.
  3. [Cucumber](</src/test/ressources/features/steat/back/BadDeliveryMonitoring.feature>): Test every case of resolution, when a delivery failed.
- What does not work or is simulated:
  - If the COO's service had resolutions, and it goes down, it's not saved in the database.
- (optional) 1 design choice I am proud of, 1 known limit:
  - The system of strategy is great, as it allows me to add more cases in the future.

## Elisa-Elena ARGHIR — A3*
- My commits appear under the name(s) / address(es): Arghir Elisa-Elena <arghirelisaelena@gmail.com>
- Demo in 3 steps (what we will see on screen):
  1. Front + Postman: start the Runner on "A3 failed deliveries" in the background, then Alice places an order and follows its delivery on the tracking page.
  2. Admin page: the failure rate is above 20 %, so the `FAILURE_RATE` alert appears there and in the STEat log.
  3. Cucumber: a delivery 20 min late gives a `MAJOR_DELAY` alert, and if the monitoring, the log, the admin page or PS7 is down, the rest still works.
- What does not work or is simulated:
  - the major delay (> 15 min) is shown with Cucumber, live it needs a real wait;
- (optional) 1 design choice I am proud of, 1 known limit:
  - Choice: the monitoring is an isolated observer of the deliveries: if it or one alert channel fails, the rest keeps working.
  - Limit: the major delay that can not be shown live 

## Ezedine BARATLI — AI3*
- My commits appear under the name(s) / address(es): Ezedine-Baratli <ezedine.baratli@etu.unice.fr>
- Demo in 3 steps (what we will see on screen):
  1. Front: open the PolyPizza menu and add a dish to the cart → a "Suggestions" block shows dishes chosen by a local AI model (Ollama, llama3.2). The STEat log shows `AI answer: [...] -> kept: [...]`. A click on "+" adds the suggestion to the cart.
  2. Stop Ollama and add another dish → suggestions still appear, computed by the local fallback from the past orders. The log shows a warning, the customer sees no error.
  3. Cucumber / JUnit: the AI answer is too slow (timeout 2 s) or invalid (dish of another restaurant, duplicate, invented name) → it is discarded or replaced by the fallback, and the order is never blocked.
- What does not work or is simulated:
  - The AI is a small local model (no commercial service); its choice is not deterministic and the demo restaurants have few dishes, so it often has little choice.
  - The first recommendation after a long idle time can use the fallback while the model loads (the backend warms it up at startup to limit this).
  - The user habits (past orders, average price) are sent to the AI, but their effect is hard to see on screen with the demo data.
  - "Active dish" in the requirement is simplified to "dish present in the menu".
- (optional) 1 design choice I am proud of, 1 known limit:
  - Choice: the AI is treated as an untrusted external service: the model only answers with numbers from a list of candidate dishes, the answer is validated (same restaurant, max 2 dishes, one per category), and a timeout + fallback guarantees the order always works.
  - Limit: the quality of the suggestions depends on a small model and on the amount of dishes and past orders, which is low in the demo data.

## Amine BOUROUINA — R5*
- My commits appear under the name(s) / address(es):
- Demo in 3 steps (what we will see on screen):
- What does not work or is simulated:
- (optional) 1 design choice I am proud of, 1 known limit:

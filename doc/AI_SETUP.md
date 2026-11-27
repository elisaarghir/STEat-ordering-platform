# AI recommendation service (AI3*) - setup

By default STEats uses a **mock** AI (`MockExternalAIServiceClient`): nothing to configure, used by tests and CI.
To use a **real model**, set environment variables before starting the app. No variable = mock.

| Variable | Required | Meaning | Example |
|---|---|---|---|
| `STEATS_AI_URL` | yes | URL of an OpenAI-compatible `chat/completions` endpoint | `http://localhost:11434/v1/chat/completions` |
| `STEATS_AI_MODEL` | no | Model name (default `llama3.2`) | `llama3.2` |
| `STEATS_AI_KEY` | no | API key, sent as `Authorization: Bearer <key>` | `sk-...` |

## Option A - local model with Ollama (free, no key)
1. Install Ollama (https://ollama.com), then: `ollama pull llama3.2`
2. Start STEats with (PowerShell):
   ```powershell
   $env:STEATS_AI_URL = "http://localhost:11434/v1/chat/completions"
   $env:STEATS_AI_MODEL = "llama3.2"
   ```
   In IntelliJ: Run > Edit Configurations > Environment variables.

## Option B - online provider with an API key
```powershell
$env:STEATS_AI_URL = "<provider chat/completions URL>"
$env:STEATS_AI_MODEL = "<model name>"
$env:STEATS_AI_KEY = "<your key>"
```
**Never write the key in the code or commit it** (keep it in the environment only).

## How it fits the design
- `LLMExternalAIServiceClient` implements `ExternalAIServiceClient`: nothing else changes.
- It sends only the restaurant name, the dishes in the cart and the menu dish names (no user data).
- The model answer is only used to pick names; names not in the menu are dropped, then `SuggestionValidator` applies the rules.
- Any failure (timeout, HTTP error, bad answer) -> exception -> `ResilientRecommendationStrategy` uses `LocalFallbackStrategy`.
- The call is bounded to 2 s (client timeout 1.8 s). A slow local model will therefore often fall back: this is the expected behaviour of the requirement.


## User habits sent to the AI

When the recommendation is asked for a known user (`GET /api/order/{id}/recommendations`), the prompt also contains the habits computed from his past orders (`UserTasteProfile`): number of orders, average order price, average dish price, most ordered dishes and categories, and the current cart total. A user without history gets the same prompt as before. The answer is still validated (same restaurant, max 2 dishes, one per category) and the fallback still applies.

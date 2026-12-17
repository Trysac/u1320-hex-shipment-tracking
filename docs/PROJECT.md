# Project record

## Objective

Shipment tracking with DDD (Shipment aggregate as a state machine) and a gRPC adapter with server streaming

## Scope

- In scope: the public API documented in [README.md](../README.md), documented and tested.
- Out of scope: anything that needs dependencies or I/O without an accepted ADR.

## Timeline

| Date | Event |
|---|---|
| 2026 | Repository created from the factory utility template. |

## Effort metrics

Measured values only; a value that has not been measured stays "pending measurement".

| Metric | Value |
|---|---|
| Tokens (input / output) | 1853443 / 159512 |
| Hours (human) | pending measurement |
| Cost (USD) | 1.1055 |

## Factory run u1320 (measured from API usage)

| Date (UTC) | Phase | Model | Batch | Input | Output | Cache write | Cache read | Cost (USD) |
|---|---|---|---|---|---|---|---|---|
| 2026-12-17 | generation | glm-5.3 | yes | 6351 | 32281 | 0 | 0 | 0.1509 |
| 2026-12-17 | generation | glm-5.3 | yes | 1239 | 49078 | 0 | 5120 | 0.2190 |
| 2026-12-17 | fix-1 | glm-5.3 | no | 153880 | 32402 | 0 | 449472 | 0.4749 |
| 2026-12-17 | fix-2 | glm-5.3 | no | 57276 | 6124 | 0 | 95040 | 0.1318 |
| 2026-12-17 | audit | deepseek-v4.1-flash-1017 | no | 232215 | 23627 | 0 | 830720 | 0.1030 |
| 2026-12-17 | docs | deepseek-v4.1-flash-1017 | no | 22130 | 16000 | 0 | 0 | 0.0258 |

Total: $1.1055. Prices: huawei line, as measured by its adapter. Providers serve the current version of each model id, so the date tells which version answered; versions, launch stages and price sources per line are in the factory's model register (docs/MODELS.md).

### Run summary

| Field | Value |
|---|---|
| Configuration | config-2 |
| Generation model | glm-5.3 |
| Generation effort | low |
| Fix rounds | 2 |
| Elapsed (queue to ready) | 470.7 min |

| Round | Gate results |
|---|---|
| 0 | format ok, lint failed |
| 1 | format ok, lint failed |
| 2 | format ok, lint ok, semgrep ok, tests ok, docs ok, secrets ok, audit ok, osv ok |

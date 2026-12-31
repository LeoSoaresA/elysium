# 2. Four-state values, up to 64 bits

- **Status:** Accepted
- **Date:** 2026-12-31

## Context
Buses, tri-state outputs and uninitialized state are central to teaching datapaths.

## Decision
Values are `0`, `1`, `X`, `Z`. A `Signal` has 1 to 64 bits, stored in two `long` masks.

| unknown bit | value bit | Meaning |
|---|---|---|
| 0 | 0 | 0 |
| 0 | 1 | 1 |
| 1 | 0 | Z |
| 1 | 1 | X |

## Consequences
- Bus operations are cheap bit operations.
- Buses wider than 64 bits must be split.

## Alternatives
`boolean` (cannot express X or Z); the nine values of IEEE 1164 (more than the teaching goal needs).

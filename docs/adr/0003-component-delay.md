# 3. Per-component delay, default 1

- **Status:** Accepted
- **Date:** 2026-12-31

## Context
Students should be able to see signals propagate, and feedback circuits such as latches must behave.

## Decision
Each component has an integer delay in abstract time units. The default is 1. A delay of 0 is resolved in delta cycles.

## Consequences
- Propagation can be shown step by step.
- A loop with delay advances time forever, so settling needs an event limit.

## Alternatives
Zero delay everywhere: simpler to read, but hides propagation.

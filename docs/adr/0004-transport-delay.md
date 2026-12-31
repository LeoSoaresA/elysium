# 4. Transport delay in v0.1

- **Status:** Accepted
- **Date:** 2026-12-31

## Context
A pulse shorter than a component delay can be propagated (transport) or filtered out (inertial, the VHDL default).

## Decision
v0.1 uses transport delay: every change is propagated.

## Consequences
- The scheduler is simpler.
- With delays greater than 1, results may differ from a VHDL simulation. Revisit before VHDL export.
- With every delay equal to 1 and integer time, both models give the same result.

## Alternatives
Inertial delay.

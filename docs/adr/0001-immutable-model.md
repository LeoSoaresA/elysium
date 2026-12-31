# 1. Immutable design model

- **Status:** Accepted
- **Date:** 2026-12-31

## Context
The model is edited by the UI, read by the simulator and must support undo/redo.

## Decision
The model uses records. Every edit returns a new `Circuit`.

## Consequences
- Undo/redo is a stack of versions.
- The simulator never reads a half-edited circuit.
- Collections must be copied defensively, preserving insertion order (`Map.copyOf` does not).
- Edits allocate new objects, which is acceptable at the expected circuit sizes.

## Alternatives
A mutable model with reversible commands: less allocation, more code to keep undo correct.

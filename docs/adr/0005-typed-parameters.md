# 5. Typed component parameters

- **Status:** Accepted
- **Date:** 2026-12-31

## Context
Components are configured rather than duplicated: one register type with optional enable and reset, instead of one type per combination. Integers alone cannot express switches or choices such as the clock edge.

## Decision
A parameter value is a `ParamValue`: `IntValue` (`long`), `BoolValue` or `ChoiceValue`. The component catalog describes each parameter (type, default, accepted values).

Size and optional pins are parameters. Different behavior is a different component type. Port ids are names (`d`, `clk`, `en`), never positions of optional pins.

## Consequences
- The property inspector can build its controls from the catalog.
- The file format (v0.2) stores numbers, booleans and strings.
- Lists (splitter ranges) will be a new `ParamValue` case.

## Alternatives
`Map<String, Integer>` (booleans as 0 and 1, no choices); `Map<String, Object>` (no type safety).

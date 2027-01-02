# Domain model

The model separates **what was designed** (`elysium-model`) from **what is running** (`elysium-sim`).

## Structure

```mermaid
classDiagram
    Project "1" o-- "*" Circuit
    Circuit "1" o-- "*" ComponentInstance
    Circuit "1" o-- "*" Net
    Net "1" o-- "1..*" PinRef
    ComponentInstance --> ComponentRef
    PinRef --> ComponentInstance
    ComponentRef <|-- Builtin
    ComponentRef <|-- Subcircuit
    Subcircuit --> Circuit
```

| Type | Contents |
|---|---|
| `Project` | Circuits and the top circuit |
| `Circuit` | Id, name, component instances, nets |
| `ComponentInstance` | Id, label, reference, parameters |
| `ComponentRef` | `Builtin(typeId)` or `Subcircuit(circuitId)` |
| `Net` | Id, optional name, set of pins |
| `PinRef` | Component id and port id |
| `PortSpec` | Port id, direction (IN or OUT), width |

Layout is not needed by the engine and lives in `model.layout`:

- `ProjectDocument` pairs a `Project` with one `CircuitLayout` per circuit. It is what gets saved and edited.
- `CircuitLayout` holds `ComponentPlacement`s and `Annotation`s.
- A placement gives the top-left corner of the symbol, in grid units, after mirroring (left to right) and then rotating clockwise.
- `x` grows to the right and `y` downwards. `mirrored` swaps left and right (a reflection about the vertical axis).

## Ports

- Built-in ports come from a catalog and may depend on parameters (number of inputs, width).
- Subcircuit ports are derived from the pin components inside it (`pin.input`, `pin.output`).
- A subcircuit port id is the id of the inner pin component, so renaming a pin keeps connections.
- Ports are listed in the order the pins were added.

## Invariants and diagnostics

**Invariants** make an operation fail:

- duplicate ids;
- a pin that belongs to two nets;
- a `PinRef` to a component that does not exist;
- recursive subcircuits;
- connecting to a port that does not exist.

Removing a component also removes its pins from all nets. Empty nets are dropped.

**Diagnostics** describe a circuit that can be edited but may not be ready to run:

| Diagnostic | Severity |
|---|---|
| Width mismatch in a net | Error |
| Missing subcircuit | Error |
| Dangling port (the subcircuit interface changed) | Error |
| Invalid component (unknown type or parameters) | Error |
| Floating input | Warning |
| Multiple drivers | Warning |

Elaboration refuses circuits with errors.

## Values

`LogicValue` is `ZERO`, `ONE`, `X` (unknown) or `Z` (high impedance). `Signal` holds 1 to 64 bits.

**Net resolution**, bit by bit: `Z` yields to the other driver, equal values stay, anything else is `X`. A net with no driver is `Z`.

**Gates**, bit by bit, read `Z` as `X`:

| Gate | Rule |
|---|---|
| AND | any 0 gives 0; all 1 gives 1; otherwise X |
| OR | any 1 gives 1; all 0 gives 0; otherwise X |
| XOR | any unknown gives X; otherwise odd parity |
| NOT | swaps 0 and 1; otherwise X |

NAND, NOR and XNOR are the negation of AND, OR and XOR.

**Formatting:**

- Binary shows each bit as `0`, `1`, `X` or `Z`.
- Hexadecimal shows a 4-bit group as a digit if all bits are known, `Z` if all are `Z`, otherwise `X`.
- Decimal (unsigned or two's complement) shows `Z` if all bits are `Z`, `X` if any other bit is unknown.

## Simulation

```mermaid
flowchart LR
    P[Project] --> E[Elaborator] --> N[Flat netlist] --> S[Scheduler]
```

- **Elaborator:** expands the hierarchy and merges nets across subcircuit pins.
- **InstancePath:** identifies each instance, for example `cpu/alu/adder0`.
- **ComponentBehavior:** reads inputs and writes outputs. State lives in the netlist node.
- **Scheduler:** orders events by `(time, delta)`. It applies all changes of an instant, then evaluates the affected components once.
- **Start:** input pins start at 0, gate outputs start at `X`, every node is evaluated at time 0.
- **Oscillation:** settling stops after a configurable number of events and reports it.

## Parameters

A `ComponentInstance` maps parameter names to a `ParamValue`: integer, boolean or choice. See [ADR 0005](adr/0005-typed-parameters.md).

## Netlist

Pins inside subcircuits dissolve into nets. Pins of the top circuit stay as nodes: they are the outside world. Lookups take the path of the circuit instance that holds the pin or net.

## Engine

- `step` runs the next time that has events, `runFor` advances a duration, `settle` runs until stable.
- `setInput` takes effect on the next run. A clock is driven this way too.
- Behavior state is immutable and belongs to each node.
- Runs report `STABLE`, `PENDING` or `OSCILLATING`.

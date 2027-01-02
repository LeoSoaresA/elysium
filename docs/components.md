# Built-in components

| Type id | Ports | Parameters (default, range) |
|---|---|---|
| `gate.and`, `gate.or`, `gate.nand`, `gate.nor`, `gate.xor`, `gate.xnor` | `in0`, `in1`, ... and `out` | `inputs` (2, 2 to 64), `width` (1, 1 to 64), `delay` (1, 0 to 1,000,000) |
| `gate.not` | `in`, `out` | `width`, `delay` |
| `reduce.and`, `reduce.or`, `reduce.nand`, `reduce.nor`, `reduce.xor`, `reduce.xnor` | `in` (bus), `out` (1 bit) | `width` (8, 2 to 64), `delay` |
| `pin.input` | `out` (inside its circuit) | `width` |
| `pin.output` | `in` (inside its circuit) | `width` |

When a circuit is used as a subcircuit, each pin becomes a port whose id is the pin's component id.
`ProjectEditor.connect` rejects new connections to ports that do not exist.

Reduction gates apply the gate rules across the bits of one bus.

# Product vision

Elysium is a visual simulator of digital circuits and microprocessors for **teaching Computer Organization and Architecture**, in the tradition of textbooks such as those by Hayes, Tanenbaum, and Patterson & Hennessy. Its main reference tool is Hades (Hamburg Design System).

## Who it is for

Students and instructors who need to see how a datapath and its control work, step by step.

## Principles

1. **Visual clarity** comes before feature count.
2. **Everything is observable:** any register or bus can be inspected in binary, hexadecimal or decimal.
3. **Circuits explain themselves:** annotations can be placed on the schematic.
4. **Hierarchy mirrors the textbook:** gates build an adder, adders build an ALU, the ALU is part of a CPU.
5. **Learning by example:** `examples/` will hold didactic CPUs.

## Non-goals

- Analog or electrical simulation.
- Physically accurate timing: delays are abstract time units.

## Later

VHDL export (v1.x).

## Direction by version

| When | Items |
|---|---|
| v0.1 | Reduction gates (`reduce.*`) |
| v0.3 | Splitter and merger, mux, tri-state, rotation, tunnels, quick reconfiguration |
| v0.5 | Clock, registers, register file, RAM/ROM, ALU |
| v0.6 | Waveform view and advanced inspector |
| After v1.0 | Pipelined CPUs in `examples/` |

Design notes:

- Rotation and tunnels belong to the layout, not to the model.
- The clock is an external stimulus, like a switch.
- A textbook pipeline writes the register file in the first half of the cycle and reads it in the second.

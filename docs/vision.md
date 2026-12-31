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

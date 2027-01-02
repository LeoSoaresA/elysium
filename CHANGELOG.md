# Changelog

The format follows [Keep a Changelog](https://keepachangelog.com/), and the project uses [Semantic Versioning](https://semver.org/).

## [Unreleased]

### Added

- Layout types: component placements, annotations and the project document.
- `elysium-io`: saving a project as a folder of JSON files.

### Fixed

- An invalid pin is reported only in its subcircuit.
- Port specs, choice options and component type definitions are validated.
- The simulator rejects a non-positive event limit and fails on time overflow.
- Effective parameters keep their declaration order.

## [0.1.0] - 2027-01-01

First release: the headless simulation engine. There is no user interface and no file format yet.

### Added

- Four-state values (`0`, `1`, `X`, `Z`) and buses of up to 64 bits, with binary, hexadecimal and decimal formatting.
- Immutable circuit model with hierarchical subcircuits.
- Component catalog with typed parameters: logic gates, NOT, reduction gates and pins.
- Circuit diagnostics: invalid components, missing subcircuits, dangling ports, width mismatches, floating inputs and multiple drivers.
- Elaboration of the hierarchy into a flat netlist.
- Event-driven simulation with per-component transport delay, delta cycles and oscillation detection.
- Acceptance circuits: full adder, SR latch and ring oscillator.

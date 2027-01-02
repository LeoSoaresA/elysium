# 6. Project file format

- **Status:** Accepted
- **Date:** 2027-01-01

## Context

A project must be saved, reviewed in Git and shared with students. A circuit that still has diagnostics must be saved too, so saving cannot depend on the component catalog.

## Decision

A project is a **folder**: one manifest and one JSON file per circuit.

```
half-adder-demo/
├─ elysium.json
└─ circuits/
   ├─ full-adder.json
   └─ half-adder.json
```

### Manifest (`elysium.json`)

```json
{
  "formatVersion": 1,
  "top": "full-adder",
  "circuits": ["circuits/full-adder.json", "circuits/half-adder.json"]
}
```

Paths are relative, use `/` and must stay inside the project folder.

### Circuit file

```json
{
  "formatVersion": 1,
  "id": "half-adder",
  "name": "Half adder",
  "components": [
    { "id": "a", "type": "pin.input" },
    { "id": "b", "type": "pin.input" },
    { "id": "xor", "type": "gate.xor" },
    { "id": "and", "type": "gate.and", "params": { "delay": 2 } },
    { "id": "s", "type": "pin.output" },
    { "id": "c", "type": "pin.output" }
  ],
  "nets": [
    { "id": "a", "pins": ["a/out", "and/in0", "xor/in0"] },
    { "id": "b", "pins": ["and/in1", "b/out", "xor/in1"] },
    { "id": "s", "name": "sum", "pins": ["s/in", "xor/out"] },
    { "id": "c", "name": "carry", "pins": ["and/out", "c/in"] }
  ],
  "layout": {
    "components": [
      { "id": "a", "x": 2, "y": 2 },
      { "id": "b", "x": 2, "y": 8 },
      { "id": "xor", "x": 10, "y": 3 },
      { "id": "and", "x": 10, "y": 7, "rotation": 90 },
      { "id": "s", "x": 18, "y": 3 },
      { "id": "c", "x": 18, "y": 7 }
    ],
    "annotations": [
      { "text": "S = A xor B", "x": 10, "y": 1 }
    ]
  }
}
```

### Model and layout

`Circuit` stays purely logical. Layout lives in the `model.layout` package:

- `CircuitLayout` holds the positions and annotations of one circuit.
- `ProjectDocument` pairs a `Project` with a `CircuitLayout` per `CircuitId`. Its layout entries must refer to existing circuits and components.

Moving a component changes the document, never the `Project`.

### Files and paths

- `elysium-io` remembers the file each circuit was loaded from and reuses it on save. The model knows no paths.
- A new circuit gets `circuits/<slug>.json`. The slug is the id without accents, in lower case, with anything outside `a-z`, `0-9`, `_` and `-` replaced by `-`, at most 64 characters.
- An empty slug or a Windows device name (`con`, `nul`, `com1`, ...) gets the prefix `circuit-`.
- A slug already taken, ignoring case, gets `-2`, `-3` and so on. The id inside the file never changes.
- A path in the manifest must be relative, use `/`, end in `.json` and have no `.`, `..`, empty segment, `\` or `:`. Its real location must be inside the project folder.
- Paths are unique ignoring case, so a project works on Windows and Linux alike.
- Saving never deletes a file and never overwrites one that was not loaded as part of this project. Saving into a folder that holds another manifest fails. Orphan files are revisited when circuits can be removed (v0.3).
- Circuit files are written first and `elysium.json` last, each to a temporary file that is then moved into place. Each file is atomic; the folder as a whole is not.

### Rules

**References**

- A component has either `type` (built-in) or `circuit` (subcircuit id), never both.
- Subcircuits are referenced by id. Only the manifest knows file paths.
- A pin is `"component/port"`. Ids cannot contain `/`, so this is unambiguous.

**Values and defaults**

- `params` holds exactly what the instance holds (sparse). Integers, booleans and strings map to `IntValue`, `BoolValue` and `ChoiceValue`. `null`, decimals and integers outside the `long` range are rejected.
- Absent `label`, `name`, `params`, `rotation`, `mirrored`, `layout` and `annotations` mean empty, 0 or false.
- The same fields written with those values (`"rotation": 0`, `"params": {}`, `"label": ""`) are accepted, and omitted on the next save.
- An entry inside `params` is never dropped, even when it equals the catalog default.

**Order and determinism**

- Anything whose order matters is an array: circuits, components and nets keep their order.
- Pins inside a net are a set, written sorted by component id and then port id (not by the joined string), comparing with `String.compareTo`.
- `layout.components` follows the order of `Circuit.components()`. Annotations keep their list order.
- Keys are written in a fixed order (parameters by name), indented by 2 spaces, in UTF-8 without BOM, with LF line endings and a final newline.

**Layout**

- Coordinates are integers in grid units. `rotation` is 0, 90, 180 or 270.
- A component may have no layout entry. An entry for a missing component is rejected.

### Loading

| Situation | Result |
|---|---|
| Malformed JSON, trailing content, unknown field, duplicate object key | Load fails |
| Repeated circuit, component or net id | Load fails |
| Same pin twice in a net, same component twice in `layout.components` | Load fails |
| Listed file missing, invalid or repeated path | Load fails |
| `formatVersion` missing, not an integer or lower than 1 | Load fails |
| Broken invariant (pin in two nets, recursion) | Load fails |
| Newer `formatVersion` | Load fails, saying so |
| Unknown type, invalid parameter, missing subcircuit, dangling port | Loads, reported as diagnostics |

### Versioning

- Every file has a `formatVersion`. Each file is migrated on its own when loaded, so a migration cannot depend on other files.
- Saving writes every file in the current version.
- A change to the format **or to a catalog default** increments it and adds a migration, applied to the JSON tree before mapping. A migration of a default writes the old value into instances that omitted it.
- A test pins the catalog defaults, so changing one without a migration fails the build.
- Sample projects of every released version are kept as tests and must keep loading.

### Code

- A new module, `elysium-io`, depends only on `elysium-model` and is the only one that uses Jackson 3.1.
- `elysium-io` maps its own records to the model. The model has no serialization annotations.
- Layout types live in `elysium-model`, in a `layout` package that `elysium-sim` does not use.

## Consequences

- Moving a component changes only the layout section.
- A round-trip test must compare order explicitly, because `Map.equals` ignores it.
- Wire routes and tunnels are not in version 1. They arrive with the editor (v0.3) as version 2.
- Integers above 2^53 are exact in Elysium but may lose precision in other JSON tools.
- Sharing a project means sharing a folder. A single-file package can later be a zip of it.

## Alternatives

- **One file per project:** simpler to share, worse diffs and merge conflicts.
- **XML:** schema validation, but more verbose.
- **Layout in separate files:** cleaner logic diffs, twice as many files to keep consistent.
- **Saving effective parameters:** immune to new defaults, but needs the catalog to save and cannot save an unknown type.

# ADR 0003: Infer primitive types in Phase 2

- **Status:** Accepted for the prototype
- **Date:** 2026-12-06

## Context

The Phase 1 grammar supports literals, declarations, arithmetic, and print
statements but has no explicit type annotations, blocks, or functions. A
useful Phase 2 should validate names and operand types without claiming a
complete AS4 type system.

## Decision

Add a source-ordered top-level symbol table and infer one of `Number`,
`String`, or `Boolean` from each declaration initializer. Numeric unary and
binary arithmetic requires `Number` operands. `print` accepts any prototype
type. Undefined names and duplicate declarations are semantic diagnostics.

## Consequences

- `check` performs semantic analysis in addition to lexing and parsing.
- `run` rejects semantic errors before evaluating the program.
- Type annotations, scopes, reassignment, control flow, functions, classes,
  generics, and nullability remain open and are not implied by this decision.

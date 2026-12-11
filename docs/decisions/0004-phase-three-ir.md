# ADR 0004: Introduce a source-located IR before selecting a production backend

- **Status:** Accepted for the prototype
- **Date:** 2026-12-06

## Context

The compiler needs an explicit representation between semantic analysis and
execution. The production backend decision is open and must be based on
performance, startup time, output size, portability, debugging, security, and
maintenance evidence.

## Decision

Lower the existing AST to a small source-located IR, apply safe constant
folding, and execute that IR with a prototype interpreter. Do not select or
claim a production backend in this ADR.

## Consequences

- The IR is independently testable and provides a boundary for later
  optimization and code generation.
- The prototype runtime will continue to report division by zero at runtime;
  the optimizer does not erase this diagnostic.
- Backend benchmarks and source-mapped debugging are still required before
  selecting a production target.

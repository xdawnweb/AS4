# Phase 2 type system (prototype)

This document defines the first statically checked type rules for the current
AS4 subset. It is intentionally not the final AS4 type-system specification.

## Types

The prototype has three primitive types:

- `Number`: decimal numeric literals
- `String`: quoted string literals
- `Boolean`: `true` and `false`

Declarations infer their type from their initializer. Explicit type
annotations, `null`, collections, user-defined types, generics, and inference
across control-flow paths are not part of this phase.

## Name resolution

The current grammar has no block or function declarations, so declarations
belong to one source-ordered program scope. A name must be declared before it
is used. Declaring a name more than once is an error. Initializer expressions
are resolved before their declaration is added to the symbol table, so a
declaration cannot refer to itself.

## Expression rules

| Expression | Type rule |
| --- | --- |
| Number literal | `Number` |
| String literal | `String` |
| Boolean literal | `Boolean` |
| Variable reference | Type recorded for the resolved symbol |
| Unary `-x` | `x` must be `Number`; result is `Number` |
| `x + y`, `x - y`, `x * y`, `x / y` | Both operands must be `Number`; result is `Number` |
| `print(x)` | Accepts any of the three primitive types |

Division by zero remains a runtime diagnostic. `let` and `const` are both
recognized declarations; reassignment and mutability checking are deferred
until assignment syntax exists.

## Diagnostics

Undefined names, duplicate declarations, and invalid operand types are
compile-time errors and include the source location. The interpreter retains
defensive checks for invalid runtime states.

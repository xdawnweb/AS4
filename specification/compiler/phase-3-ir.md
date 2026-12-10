# Phase 3 intermediate representation (prototype)

The compiler lowers the Phase 1/2 AST into a small, source-located IR before
execution. The current IR supports declarations, print operations, primitive
constants, variable loads, unary negation, and numeric arithmetic.

The first optimizer performs constant folding for numeric expressions. It
preserves source locations and does not fold division by zero, leaving that
condition to produce the normal runtime diagnostic.

The current execution target is an IR interpreter. This is a prototype
backend, not a decision that the production AS4 backend will be an interpreter
or JVM bytecode. Native, JVM, LLVM-based, and WebAssembly targets remain open
until comparative benchmarks and debugging/security requirements are
available.

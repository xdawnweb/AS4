# AS4 Java compiler prototype

This module contains the Phase 1-3 prototype: source scanner, parser, AST,
semantic analyzer, source-located IR, constant-folding pass, diagnostics, CLI,
and a deliberately small IR interpreter. The canonical syntax is in
`../../specification/grammar/as4.ebnf`, current type rules are in
`../../specification/type-system/phase-2.md`, and IR behavior is described in
`../../specification/compiler/phase-3-ir.md`.

`convert-as <input.as> <output.as4>` converts a deliberately limited
ActionScript source subset: typed or untyped `var`/`const` declarations and
`trace(...)` statements, plus full-line `//` comments. The result is parsed
and semantically validated by the AS4 compiler before it is written. This is
not a general AS3/AS2 converter; unsupported syntax is rejected rather than
copied as if it were valid AS4.

Build and test from the repository root with `./mvnw -pl compiler/java -am
verify` (or `mvn` if the wrapper is not present).

The interpreter is not the final AS4 runtime. Assignment, functions, modules,
and AS3 compatibility are outside this prototype.


## Java's architectural ownership

Java remains the authoritative AS4 compiler and runtime implementation,
including lexical/syntactic analysis, semantic analysis, IR and shared JVM
APIs. It also owns the Java language server and Maven-based Java modules.
Specialized Haxe SWC/FXPL archive internals, TypeScript IDE code, Julia
numerical services and F# .NET policy/orchestration modules do not replace
Java's compiler/runtime role.

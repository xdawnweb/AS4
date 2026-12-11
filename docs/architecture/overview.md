# Initial architecture

## Fixed direction

- The project defines a new language in the ActionScript family; AS3
  compatibility is a measured migration goal, not a promise of full
  compatibility.
- Java owns the compiler and the authoritative runtime behavior.
- Java remains the authoritative compiler/runtime. Java libraries live under
  `libraries/java`; Haxe animation/game/geometry and Julia numerical/mesh
  modules live under `modules/`. Haxe and Julia are connected through the
  loopback mesh-analysis/conversion API, but the compiler does not yet expose
  these libraries to AS4 source.
- CoffeeScript, LiveScript, JScript, JVM Java/Kotlin, and Dart
  metadata/build helpers under `libraries/` are host-side tools only. They are
  not dependencies of the compiler/runtime, do not add AS4 syntax or module
  resolution, and cannot participate in program execution unless a later
  explicitly designed integration layer is added.
- The end-user IDE is a **TypeScript application based on Eclipse Theia** in
  `ide/theia`. The current browser-targeted workbench loads a VS Code-compatible
  AS4 extension and connects to the Java language server over LSP. Theia is
  the IDE framework, not the AS4 language runtime. Electron packaging remains
  unimplemented. An F# workspace-inspection tool is built alongside
  the IDE and invoked by an extension command; it reports workspace inventory
  only and does not compile programs or alter AS4 semantics.
- Maven is the Java build system. The root Maven project aggregates the Java
  compiler, language server, and Java library module. Java is the default
  implementation platform for shared runtime APIs and future libraries. The
  animation/game slice also has Haxe APIs; Julia supplies numerical and mesh
  analysis, while Haxe supplies mesh parsing and PLY output.

## Phase 1 implementation

The compiler prototype uses a hand-written lexer and recursive-descent parser
to implement the small, canonical grammar in `specification/grammar/as4.ebnf`.
It creates an AST, performs source-ordered name resolution and primitive type
inference, reports source locations for lexical, syntax, semantic, and basic
runtime errors, lowers valid programs to a source-located IR, performs numeric
constant folding, and interprets the IR. The limited type rules are specified
in `specification/type-system/phase-2.md`; the IR prototype is specified in
`specification/compiler/phase-3-ir.md`. This implementation does not settle
the production parser technology, backend, or memory model.

## Deferred decisions

The production backend, memory model, exact AS3 compatibility profile,
complete type system, concurrency model, module/package model, database,
interoperability ABI, supported platform matrix, and GPU support require
separate specifications and evidence. Java/Haxe/Julia libraries are not yet
importable or callable from AS4 source; compiler and language-server support
for library imports and function calls remains required. No support is claimed
for unimplemented features or untested platforms.

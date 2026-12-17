# Initial architecture

## Fixed five-language architecture

The project retains all five implementation languages: **Java, TypeScript,
Haxe, Julia, and F#**. They have separate, non-competing ownership boundaries.
No language is silently replaced by another, and a module written in one
language does not imply that AS4 source code itself must be written in that
host language.

| Language | Canonical responsibility | Current repository location |
| --- | --- | --- |
| Java | Language front end, compiler pipeline, semantic analysis, IR, authoritative runtime and shared JVM APIs; compiler-side database coordination | `compiler/java`, `language-server/java`, `libraries/java`, `frameworks/java` |
| TypeScript | VS Code-style IDE/workbench, Theia integration, editor UX, extension host, LSP client, web tooling and browser UI | `ide/theia`, `build/web/nextjs` |
| Haxe | Cross-platform core libraries, SWF/AVM2 code-generation work, animation, games, graphics, geometry and native SWC/FXPL/SWZ package structures | `modules/haxe`, `libraries/haxe`, `frameworks/haxe` |
| Julia | Numerical/scientific computing, advanced math, data/analysis storage, optimization and CPU/GPU compute services; future AI/ML and accelerator backends | `modules/julia`, `libraries/julia` |
| F# | .NET functional services, security-policy evaluation and administration workflows, typed data processing, asynchronous orchestration and .NET-side tooling | `frameworks/fsharp`, `ide/fsharp`, `projects/AS4.Workspace.fsproj` |

### Ownership and non-regression rules

1. **Java remains the authoritative language implementation.** Haxe package
   management does not replace the Java compiler, parser, semantic analysis,
   language server or runtime contract.
2. **TypeScript remains the IDE language.** HaxeUI widgets embedded in Theia
   are UI components, not a replacement for the TypeScript extension host,
   editor integration or web application.
3. **Haxe owns its defined cross-platform and binary-package subsystems.**
   The SWC and FXPL archive format implementation (including archive
   creation, validation, listing, extraction and source-entry editing) stays
   Haxe-native. This is a subsystem boundary, not a migration of the whole
   compiler to Haxe.
4. **Julia remains the numerical and accelerator-compute subsystem.** Its
   current CPU-tested numerical/mesh service is implemented; vendor GPU
   backends and AI/ML runtime integration remain future work until tested.
5. **F# is a first-class fifth implementation language, not merely a helper
   used to inspect workspaces.** The current F# game framework and workspace
   utility are present. The security-policy engine, policy administration
   services and broader .NET orchestration are assigned to F# as planned
   modules; they must not be described as implemented until delivered.
6. Cross-language calls use explicit versioned contracts (initially local
   HTTP/JSON for services and LSP for editor/compiler communication). A
   future stable native ABI may use C ABI/Java FFM or WebAssembly where
   justified. Do not pass JVM, Julia or .NET managed objects directly across
   runtimes; define serialization, ownership, errors, cancellation, threading
   and version negotiation.
7. All five language toolchains have independent build/test steps. A green
   Java/Maven build alone is not evidence that TypeScript, Haxe, Julia and F#
   still build.

The five languages are implementation technologies. The language exposed to
AS4 developers remains **Xdawn ActionScript 4.0**; this architecture does not
turn Java, TypeScript, Haxe, Julia or F# into required source languages for
AS4 applications.

See [the detailed language boundary and integration plan](five-language-architecture.md)
and [ADR 0005](../decisions/0005-five-language-architecture.md).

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
complete type system, concurrency model, module/package model, stable
cross-language ABI, complete database design, supported platform matrix,
and tested GPU/AI support require separate specifications and evidence.
Java/Haxe/Julia/F# libraries are not yet universally importable or callable
from AS4 source; compiler and language-server support for module imports and
foreign function calls remains required. No support is claimed for
unimplemented features or untested platforms.

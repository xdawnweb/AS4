# ADR 0005: Retain the five-language AS4 architecture

- Status: Accepted
- Date: 2026-12-17

## Context

AS4 uses Java, TypeScript, Haxe, Julia and F#. Specialized Haxe ownership of
SWC/FXPL archive internals is required, but that must not be interpreted as
replacing the other languages or moving the whole compiler to Haxe.

## Decision

Retain all five languages with explicit boundaries:

- Java: authoritative compiler, semantic pipeline, IR, runtime and Java APIs.
- TypeScript: Theia/VS Code-style IDE, extension host, editor integration,
  LSP client and web tooling.
- Haxe: cross-platform libraries, animation/game/graphics/geometry, SWF
  backend work and Haxe-native SWC/FXPL/SWZ archive subsystems.
- Julia: scientific/numerical computing, optimization, analysis/data services,
  and planned AI/ML and CPU/GPU compute.
- F#: .NET functional services, typed data workflows, async orchestration,
  and planned security-policy evaluation and administration.

AS4 remains the user-facing programming language. These five languages are
implementation technologies and are not five source languages required of
AS4 application developers.

## Consequences

- Haxe SWC/FXPL changes do not replace Java compiler/runtime responsibilities.
- TypeScript remains the IDE and web layer even where HaxeUI components are
  embedded in the workbench.
- Julia GPU and AI/ML support is only considered available after backend-
  specific tests.
- F# is a first-class architecture member, not only a workspace utility.
  Its security-policy service is planned and must not be represented as
  already implemented.
- Cross-language integration requires versioned contracts and explicit
  ownership/lifetime/error rules.
- Changes to these boundaries require a new ADR and corresponding tests.

See [the five-language architecture contract](../architecture/five-language-architecture.md).

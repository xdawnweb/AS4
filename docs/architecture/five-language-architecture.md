# Xdawn AS4 five-language architecture contract

This document is the binding ownership map for the five implementation
languages in Xdawn ActionScript 4.0. All five are retained.

| Language | Owns | Must not silently absorb |
| --- | --- | --- |
| Java | Compiler front end, parser, semantic analysis, IR, authoritative runtime, Java libraries and LSP server | TypeScript IDE, Haxe package archive engine, Julia numerical kernels, F# .NET policy services |
| TypeScript | Theia/VS Code-style IDE, editor and extension UX, LSP client, web workbench and browser tooling | AS4 runtime semantics or the Haxe archive implementation |
| Haxe | Cross-platform libraries, animation, games, graphics/geometry, SWF backend work, SWC/FXPL/SWZ package/archive structures | Java compiler front end/runtime, TypeScript IDE orchestration |
| Julia | Numerical/scientific computing, advanced math, optimization, analysis/data services, AI/ML and GPU compute direction | Java compiler/runtime or F# policy administration |
| F# | .NET functional services, typed data processing, async orchestration, security-policy evaluation and administration | Java compiler/runtime or TypeScript editor/workbench |

## Implemented versus planned

- Java compiler prototype, Java LSP server and Maven modules: implemented
  baseline.
- TypeScript Theia IDE and AS4 extension: implemented baseline.
- Haxe animation/game/geometry modules and Haxe-owned SWC/FXPL package
  subsystem: implemented source baseline; validate each release with Haxe CI.
- Julia numerical/mesh service and analysis store: implemented baseline;
  CPU-tested. Vendor GPU and AI/ML integrations remain unverified/planned.
- F# game framework and workspace inspection tool: implemented baseline.
  F# security-policy engine, policy administration and wider orchestration
  are designated future work.

## Integration contracts

- Editor to compiler: Language Server Protocol (LSP).
- TypeScript/Haxe UI to Julia analysis: loopback HTTP/JSON service with
  explicit request/response schemas.
- Java/Haxe/Julia/F# service boundaries: versioned JSON or Protocol Buffers
  messages initially; use local IPC/HTTP where process isolation is needed.
- Native interop is a later optimization, not a prerequisite. If introduced,
  define ABI versioning, memory ownership, lifetime, error propagation,
  cancellation, thread safety and platform support before exposing it.
- AS4 source imports across host-language boundaries require a separate
  language-level module/FFI specification. Host modules are not automatically
  importable by AS4 programs merely because they exist in the repository.

## Build and verification matrix

Run each language's own checks; do not treat one toolchain's success as a
substitute for the others.

| Area | Command (from repository root) |
| --- | --- |
| Java compiler, libraries, language server | `./mvnw clean verify` |
| TypeScript Theia IDE | `npm ci && npm run build` in `ide/theia/` |
| Haxe libraries and package engine | `haxe -cp modules/haxe/src -cp modules/haxe/test -main TestMain --interp` |
| Julia numerical module | `julia --project=modules/julia -e 'using Pkg; Pkg.test()'` |
| F# game framework | `dotnet run --project frameworks/fsharp/tests/As4.GameFramework.Tests.fsproj` |
| F# workspace utility | `dotnet build projects/AS4.Workspace.fsproj` |

The exact toolchain versions are governed by the root README, project files
and lockfiles. Do not upgrade one language's toolchain by silently changing
another language's source ownership.

## Change-control rule

A change that moves or removes a responsibility from one of the five
languages is an architecture change. It requires an explicit ADR, updates to
this contract and the affected module documentation, and corresponding
build/test coverage. Adding a Haxe package feature must not remove Java,
TypeScript, Julia or F# from the architecture.

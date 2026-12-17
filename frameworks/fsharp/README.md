# AS4 F# Game Framework

This F# implementation complements the Dart and Haxe AS4 game frameworks. It
owns application startup/shutdown and invokes fixed-step update and
interpolated render callbacks. Frame-time and update caps report discarded
time explicitly; callback failures put the framework in a failed state.

Build and run the dependency-free smoke tests:

```sh
dotnet run --project frameworks/fsharp/tests/As4.GameFramework.Tests.fsproj
```

The implementation is a host-language framework and does not change AS4
language syntax, compilation, or runtime behavior.


## F# ownership in the five-language AS4 architecture

F# is a first-class AS4 implementation language. Its designated areas are
.NET functional services, typed data workflows, asynchronous orchestration,
and the planned Xdawn security-policy evaluation/administration subsystem.
The current repository includes the F# game framework and workspace utility;
the policy engine and full orchestration service are roadmap work, not
implemented capabilities. F# does not replace the Java compiler/runtime or
the TypeScript IDE. See
[`docs/architecture/five-language-architecture.md`](../../docs/architecture/five-language-architecture.md).

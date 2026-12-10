# AS4 frameworks

An AS4 **framework** owns an application lifecycle or control flow and invokes
application hooks. This differs from a library, which supplies reusable APIs
that the application calls directly. Framework implementations live here;
reusable independent APIs live in [`libraries/`](../libraries/README.md).

## Implemented

| Framework | Implementation | Status |
| --- | --- | --- |
| AS4 Game Framework | Java | Initial lifecycle and fixed-step update/render orchestration |
| AS4 Game Framework | Haxe | Scene stack and lifecycle/update/render orchestration |
| AS4 Game Framework | Dart | Scene stack and lifecycle/update/render orchestration |
| AS4 Game Framework | F# | Lifecycle, capped fixed-step updates, interpolation, and explicit failure state |

These are early host-language implementations. They do not yet provide a
graphics renderer, asset pipeline, editor, or AS4 source integration. The Dart
packages are optional and do not change the Java/TypeScript/Haxe/Julia core
architecture.

The F# framework source and a dependency-free lifecycle smoke test are in
[`fsharp/`](fsharp/README.md). The Dart implementation can be checked with
`dart run frameworks/dart/tool/test.dart`; the Haxe game framework is covered
by the Haxe module test command in the root README.

Framework packages use `.fxpl`, the project-defined 7-Zip/LZMA2 source archive.
See [`package formats`](../specification/packages/formats.md) for the current
format contract and compiler commands.

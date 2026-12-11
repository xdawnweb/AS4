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

# Android build environment

This branch is the Android-only build environment. The canonical AS4 implementation is maintained on `main`.

## Branch contract

- Source of truth: `main`. Compiler, language modules, libraries, frameworks and Dart sources are checked out from this branch for every CI build.
- Android environment: `build/android`. Android Gradle project, Flutter/Next.js wrapper, Haxe launcher, packaging scripts and Android plugin integration live here.
- The build workflow checks out both branches separately: `main` into `source-main/` and `build/android` into `android-env/`. It must never copy Android environment changes back into `main`.
- Build artifacts are uploaded from the Android environment workflow. They are not committed into the canonical source branch.

## Build components

- `compiler-android/`: Android Java console host and Flutter activity.
- `ide-nextjs/`: TypeScript/Next.js IDE frontend. Node.js is used to build the static frontend; it is not assumed to be a runtime inside Android.
- `ide-flutter/`: Flutter Android host that loads the bundled offline IDE.
- `launcher-haxe/`: Haxe launcher metadata/helper source.
- `scripts/`: FXPL packaging and release-readiness checks.
- `dist/`: generated build outputs (CI artifacts).

## Important release gates

A successful Android preview build is not automatically a complete AS4 release. Julia's Android runtime, full language-to-AVM2 SWC generation, Dart-to-AVM2 compilation, signed `as4_dart.apks`, and the license-gated XAPK installer must each pass their own validation before `xdawnas4.xapk` is published.

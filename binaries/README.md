# Android binaries

- `compiler-android/`: Java compiler console and Flutter host Android application.
- `ide-nextjs/`: offline TypeScript/Next.js frontend; Node is a CI build tool only.
- `ide-flutter/`: Flutter module hosting the static IDE locally.
- `launcher-haxe/`: Haxe-generated launcher metadata consumed by the Java activity.
- `scripts/`: FXPL packaging, XAPK assembly and release validation.
- `dist/`: generated APK/OBB/FXPL outputs.

CI produces preview APK/OBB artifacts. Final XAPK assembly intentionally stops until all documented runtime, compiler and installer prerequisites are satisfied.

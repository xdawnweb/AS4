# Xdawn ActionScript 4.0 — Android build branch

This branch is exclusively for Android implementation, build scripts and Android distribution artifacts. Canonical AS4 source is read from `main` by CI and is not copied into this branch.

## Targets
- Java compiler console APK, application ID `xyz.xdawnweb.actionscript4`.
- Julia numerical service staged as source; a supported Android Julia runtime/ABI is a release prerequisite and is not currently present.
- Offline IDE: TypeScript + Next.js static export, Flutter WebView host, Java Android activity and Haxe-generated launcher metadata. Node.js is CI-only; the installed IDE makes no network requests.
- IDE OBB expansion payload.
- Non-Dart framework FXPL packages using the existing Haxe package manager.
- Separate Dart plugin APKS, gated on a real Dart-to-AVM2 compiler and signed inter-app artifact transfer.
- Final `xdawnas4.xapk`, gated on all required binaries and a dedicated license-gated installer.

## Important boundaries
1. The repository has Java compiler sources and Julia numerical/service sources, but does not currently provide a supported Julia Android runtime. No Julia Android execution is claimed.
2. Next.js is statically exported during CI and loaded locally by Flutter. No Node server runs on the device.
3. The app's first-run license screen is distinct from pre-install consent. A dedicated XAPK installer APK is required to show Apache-2.0 and require Accept before installing the payload.
4. OBB is an opaque expansion payload. XAPK is a third-party ZIP convention, not a native Android package format.
5. The Haxe packager creates SWC only from an already compiled `library.swf` and `catalog.xml`; it does not compile Java/Julia/Dart into AVM2.
6. Android apps cannot write into another app's private data. The Dart plugin needs a signature-protected ContentProvider/Binder contract or approved storage hand-off.
7. No release XAPK is published until Julia runtime, valid SWCs, Dart APKS, installer APK, signing and artifact manifests are present.

See `binaries/README.md` and `plugins/README.md`.

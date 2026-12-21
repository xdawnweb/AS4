# AS4 Dart Android plugin

This Android plugin consumes the Dart library and framework sources checked out from the canonical `main` branch. CI validates the Dart packages and creates a source bundle under `binaries/dist/dart-plugin/`.

The requested `as4_dart.apks` is deliberately not emitted until the project has a Dart-to-AS4/AVM2 compiler, valid SWF/catalog generation, a signed Android App Bundle and a signature-verified artifact-import API in the compiler APK. An APKS file is a bundletool split-install archive, not a substitute for SWC/FXPL compilation. Empty or dummy SWC/APKS files are prohibited.

# Android plugins

## as4_dart

Target output: `as4_dart.apks`.

Dart sources are pulled from `main` by CI. The intended plugin must compile Dart library code to actual AS4/AVM2 bytecode and a valid SWC, package Dart frameworks as FXPL v2, validate outputs, then deliver them through a signature-protected ContentProvider/Binder API implemented by the compiler app.

The current Haxe packager can archive FXPL sources and wrap an existing SWF/catalog as SWC. It does not transpile Dart to AVM2. No placeholder SWC or false APKS output is permitted. APKS must be generated from a signed Android App Bundle with bundletool.

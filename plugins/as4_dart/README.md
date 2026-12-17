# as4_dart plugin — implementation gate

Target: `as4_dart.apks`.

This directory reserves the Android plugin source and output location. Dart source libraries/frameworks are checked out from the canonical `main` branch by CI.

Do not emit an APKS until Dart-to-AS4/AVM2 compilation and a signed artifact receiver are implemented. The receiver must validate signatures, manifests, hashes and archive paths before importing artifacts into compiler-private storage.

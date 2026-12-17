# AS4 library catalog

An **AS4 library** provides reusable functions or data types and leaves
application flow under the caller's control. A **framework** owns a lifecycle
or execution flow and calls application-provided hooks; frameworks are
cataloged separately in [`frameworks/`](../frameworks/README.md).

## Implemented libraries

| Library | Implementation | Current capability |
| --- | --- | --- |
| Xdawn Motion | Java + Haxe | Eased scalar tweens |
| Xdawn Game Loop | Java + Haxe | Deterministic fixed-step updates and interpolation alpha |
| AS4 Numerics | Julia | Least squares, gradient descent, numerical gradients, polynomial fitting, and mesh calculations |
| AS4 Geometry | Haxe + Julia | Haxe OBJ parsing/PLY writing and Julia mesh analysis/OBJ/ASCII-STL conversion |
| AS4 Foundation APIs | Java, Haxe, Dart | Asset keys/paths, colors, event buses, object pools, vectors, bounding boxes, mesh builders, timelines, and fixed-step loops |
| AS4 Asset Catalog | CoffeeScript | Validates immutable asset records, safe relative paths, duplicate IDs, and optional SHA-256 metadata |
| AS4 Build Artifacts | CoffeeScript | Validates host build target metadata and unique, traversal-safe output paths |
| AS4 Source Index | CoffeeScript | Indexes `.as` and `.as4` sources with safe paths and duplicate detection |
| AS4 Source Manifest | Julia | Validates and deterministically orders cross-platform AS/AS4 build artifact metadata |
| AS4 Math | Fortran | Provides interpolation, normalized clamping, and 2D polygon area helpers |
| AS4 Build Diagnostics | LiveScript | Validates and consistently formats source diagnostics |
| AS4 Windows Build Environment | JScript | Reads selected Windows build settings and locates tools on `PATH` without executing them |
| AS4 JVM Artifact Integrity | Java + Kotlin | Computes streaming SHA-256 fingerprints and creates deterministically sorted artifact records |
| AS4 Dart Plugin Manifest | Dart | Validates optional plugin metadata and safe entrypoint paths |

The standalone foundation source APIs currently number 6 in Java, 8 in Haxe,
and 9 in Dart. Framework implementations are counted separately in
[`frameworks/`](../frameworks/README.md). Library releases use `.swc` and
include their source, but these current host-language source modules are not
yet compiled to SWF library artifacts.

These are optional host-language libraries and do not participate in AS4
compiler/runtime startup, language semantics, or module resolution. The
CoffeeScript, LiveScript, JScript, Java/Kotlin, and plugin-oriented Dart
packages provide host tooling only; none adds a language construct or ABI.
SWC packaging accepts an existing SWF and its `catalog.xml`, and
includes the supplied source files; it does not compile Java, Haxe, or Julia
into ActionScript bytecode. The supplied SWF's Ruffle compatibility is not
validated by the packaging command.

The JavaScript-family source packages keep independent manifests and build
outputs. Their tests can be run with `npm install` and `npm test` from
`libraries/coffeescript/` and `libraries/livescript/`. The Java/Kotlin package
is a standalone Gradle project under `libraries/jvm/`. The Julia manifest and
Fortran math modules are standalone optional libraries under `libraries/julia/`
and `libraries/fortran/`. The Windows-only
JScript helper can be smoke-tested with Windows Script Host. The optional Dart
plugin metadata package is under `libraries/dart-plugin-manifest/`; it has no
dependency on or connection to the existing Dart foundation package.

## Package formats

- **`.swc`** is a standard SWC ZIP archive containing `library.swf`,
  `catalog.xml`, and `src/`. The SWF and catalog must already have been
  produced by a compatible compiler/toolchain.
- **`.fxpl`** is the AS4-defined framework source package. New FXPL v2
  releases use a ZIP container with `fxpl.json` and source files under
  `src/`. FXPL v1 7-Zip/LZMA2 files are legacy and require conversion before
  editing with the Haxe-native package manager.
- **`.xsp`, `.xspx`, and `.xspb`** are Xdawn security policy source and
  signed binary formats; see the [security policy specification](../specification/security/policies.md).

The Haxe package manager creates, validates, lists, extracts, and edits SWC
and FXPL v2 packages. Java compiler commands delegate to the Haxe package
engine. SWC packaging does not compile host-language source into ActionScript
bytecode. The Haxe backend can compile the currently supported AS4 subset to
standard SWF/AVM2 output; Ruffle compatibility is not yet verified.

Java libraries are built and tested with the root Maven build. Haxe and Julia
modules have independent test commands documented in
[`modules/haxe/README.md`](../modules/haxe/README.md) and
[`modules/julia/README.md`](../modules/julia/README.md).

## Current integration boundary

The geometry workbench exercises the Haxe-to-Julia conversion path through the
local Julia HTTP service. The AS4 compiler currently has no import, function,
or package syntax; language-level library calls require a later
compiler/runtime integration phase. This catalog describes implemented
building blocks, not a complete game engine, 3D editor, or production-ready
cross-language ABI.

New SWC and FXPL v2 package creation and editing use the Haxe package engine in `modules/haxe/src/as4/packaging/`. SWC requires a precompiled `library.swf` and matching `catalog.xml`; packaging does not compile host-language source into ActionScript bytecode. FXPL v2 is the AS4-defined framework source archive.

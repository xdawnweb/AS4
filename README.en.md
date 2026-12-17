**Languages:** [English](README.en.md) · [Français](README.fr.md) · [Deutsch](README.de.md) · [فارسی](README.fa.md) · [العربية](README.ar.md)

# Xdawn ActionScript 4 (AS4)

Xdawn AS4 is an early-stage programming language project inspired by the
ActionScript family. The repository currently implements a small Java-based
language prototype; it is not yet a production compiler or an AS3-compatible
runtime.

## Current status

- **Phase 0:** Initial architecture and decisions are documented.
- **Phase 1:** A lexer, recursive-descent parser, AST, diagnostic reporting,
  command-line interface, and small interpreter are implemented in Java.
- **Phase 2:** Primitive type inference, source-ordered name resolution, and
  semantic diagnostics are implemented for the current grammar.
- **Phase 3:** A source-located IR, numeric constant folding, and a prototype
  IR interpreter are implemented; production backend selection remains open.
- **Haxe module:** Finite 3D vector operations, validated triangle meshes, and
  a tested position-only Wavefront OBJ reader are implemented. A shared
  HaxeUI workbench is embedded in the IDE; an OpenFL desktop scaffold is
  provided for Flash-style API compatibility.
- **Julia module:** AcceleratedKernels mesh transforms/area analysis and a
  loopback HTTP service with SQLite history are implemented. CPU is tested;
  vendor GPU backends are not.
- **Libraries:** Java and Haxe tween/fixed-step game-loop foundations,
  Julia numerical analysis, a standalone Julia build manifest and Fortran
  math library, and a Haxe/Julia 3D mesh analysis/conversion
  workflow are implemented as an initial library slice. CoffeeScript,
  LiveScript, JScript, Java/Kotlin, and Dart host utilities are isolated under
  `libraries/` and do not alter AS4 language behavior.
- **Frameworks:** Initial Java, Haxe, Dart, and F# game lifecycle frameworks
  live under `frameworks/`; framework and library definitions are distinct.
- **Package tooling:** Java CLI and IDE dialogs can package a compiled SWF as
  `.swc` or source files as a project-defined 7-Zip `.fxpl`; the Haxe SWF
  backend compiles the supported AS4 subset, Haxe builds AS4 cache archives
  using `.swz`, and AIR SDK ADT can package/sign desktop `.air` applications.
- **Phase 5 prototype:** A TypeScript-based **Eclipse Theia** browser workbench,
  AS4 VS Code-compatible language extension, Java LSP diagnostics, and manual
  check/run commands are implemented. An F# workspace-inspection utility is
  integrated with the IDE without changing the AS4 compiler/runtime.

See [the architecture overview](docs/architecture/overview.md),
[the five-language architecture contract](docs/architecture/five-language-architecture.md),
[ADR 0005 — five-language architecture](docs/decisions/0005-five-language-architecture.md),
[the library catalog](libraries/README.md),
[the frameworks catalog](frameworks/README.md),
[the package format specification](specification/packages/formats.md),
[the Xdawn security policy specification](specification/security/policies.md),
[the language grammar](specification/grammar/as4.ebnf),
[the Phase 2 type rules](specification/type-system/phase-2.md), and
[the Theia IDE](ide/theia/README.md),
[the language-server contract](specification/language-server/lsp.md),
and [architecture decisions](docs/decisions/).

## Requirements

- Oracle JDK 25.0.5.0.3
- Apache Maven 3.10.2 (or use the Maven Wrapper)
- Node.js 26.14.0 for the Theia IDE
- Haxe 4.3.7+, HaxeUI `haxeui-core` and `haxeui-html5` for the integrated
  workbench build
- .NET 10 SDK/runtime for building and using the F# IDE workspace
  inspection command
- Julia 1.13.4+ for the analysis service
- Optional AIR SDK and PKCS#12 signing certificate for `.air` packages

The Julia numerical module uses AcceleratedKernels for parallel CPU and
compatible accelerator operations, and declares optional GPU backends for
CUDA, OpenCL, AMDGPU, oneAPI, and Metal. Install only the backend packages
supported by the development machine; see [the Julia module guide](modules/julia/README.md).
AcceleratedKernels supports ARM64 CPU execution. GPU support depends on a
compatible device, driver, and Julia backend and must be validated on that
hardware.

## Build and test

From the repository root:

```sh
./mvnw clean verify
```

If Maven Wrapper has not yet been generated in your checkout:

```sh
mvn clean verify
```

## Build AS4 libraries and frameworks

The current libraries are built with their host-language toolchains. Java
produces a JAR; the Haxe and Julia modules are source libraries that are
compiled/precompiled by their consumers.

### Java libraries and frameworks

Build and test the Java library module from the repository root:

```sh
./mvnw --batch-mode -pl libraries/java -am package
```

The JAR is written to
`libraries/java/target/as4-java-libraries-0.1.0-SNAPSHOT.jar`. The root
`./mvnw verify` command also builds and tests this module alongside the Java
compiler, framework, and language server.

### Optional host-language libraries

The CoffeeScript libraries can be built and tested with
`npm install`, `npm run build`, and `npm test` in `libraries/coffeescript/`;
the LiveScript package uses the same commands from `libraries/livescript/`.
Build the Java/Kotlin
artifact-integrity library with `gradle test` in `libraries/jvm/`. The Dart
plugin-manifest package has a standalone `dart test` command in
`libraries/dart-plugin-manifest/`. The Windows-only JScript helper has a
Windows Script Host smoke test: `cscript //nologo test\smoke.js` from
`libraries/jscript/`.

These are opt-in host tools, not AS4 imports or runtime plugins. The JScript
package is Windows-only; CoffeeScript, LiveScript, Java/Kotlin, and Dart
packages have their own manifests and build/test commands.

The standalone Julia manifest library is tested with
`julia --project=libraries/julia -e 'using Pkg; Pkg.test()'`. The Fortran math
library's GNU Fortran test command is documented in
[`libraries/fortran/README.md`](libraries/fortran/README.md). Run the F#
framework smoke test with
`dotnet run --project frameworks/fsharp/tests/As4.GameFramework.Tests.fsproj`.

### Package libraries and frameworks

The compiler can package an already compiled standard SWF with its SWC catalog
and source files, or compress framework source files into the project-defined
`.fxpl` 7z format using LZMA2 compression:

```sh
java -jar compiler/java/target/as4-compiler-0.1.0-SNAPSHOT-all.jar \
  package-fxpl as4-game 0.1.0 frameworks/java/src/main/java as4-game.fxpl
java -jar compiler/java/target/as4-compiler-0.1.0-SNAPSHOT-all.jar \
  package-swc library.swf catalog.xml libraries/java/src/main/java as4-library.swc
```

The SWC command delegates ZIP creation and input validation to the Haxe
packager in `modules/haxe/src`; Haxe must be available on `PATH` or through
`HAXE_BIN`. FXPL creation and editing also require the 7-Zip command-line tool (`7z`); set `AS4_7Z_BIN` if needed. The FXPL manifest identifies its canonical container as `7z` and compression as `LZMA2`. It packages existing compiler output and source files; it does not
compile host-language sources to SWF. The Theia IDE exposes all package
operations as GUI commands.

Package every current framework source tree as a source-included FXPL release:

```sh
scripts/package-frameworks.sh 0.1.0
```

The script writes archives under `build/packages/frameworks/`. A library SWC
still requires its compiled `library.swf` and matching `catalog.xml`; source
files are included in the resulting SWC by the packaging command.

### Haxe libraries and frameworks

Run the Haxe library tests (which compile the animation, game-loop, and
geometry source):

```sh
haxe -cp modules/haxe/src -cp libraries/haxe/src -cp frameworks/haxe/src \
  -cp modules/haxe/test -main TestMain --interp
```

Haxe libraries and frameworks are consumed as source modules by adding
`-cp modules/haxe/src -cp libraries/haxe/src -cp frameworks/haxe/src` to a
Haxe project. The HaxeUI workbench used by Theia includes an interactive
Tween/TimelineTrack animation and fixed-step game-loop preview. To compile the
workbench, first install its HaxeUI dependencies and then build the bundle:

```sh
haxelib install haxeui-core
haxelib install haxeui-html5
npm run build:haxe-ui --prefix ide/theia
```

The generated workbench bundle is placed in the Theia extension's ignored
`media/` build directory.

### Xdawn security policies

The compiler supports editable `.xsp` / `.xspx` policy sources and signed
`.xspb` policy bundles. Use the IDE's security policy commands to create and
edit source drafts, sign layered policies, add a layer into a new bundle, and
verify signatures. The F# helper creates IDE policy templates; Java validates
and signs them. CLI users can also create policies. Security keys and bundles
must be managed as described in the
[policy specification](specification/security/policies.md).

### Compile AS4 to SWF and create an SWZ cache

The compiler translates the currently supported AS4 syntax to Haxe and
requires Haxe on `PATH` (or `HAXE_BIN`):

```sh
java -jar compiler/java/target/as4-compiler-0.1.0-SNAPSHOT.jar \
  compile-swf examples/hello.as4 build/hello.swf
java -jar compiler/java/target/as4-compiler-0.1.0-SNAPSHOT.jar \
  package-swz build/hello.swf build/hello.swz
java -jar compiler/java/target/as4-compiler-0.1.0-SNAPSHOT.jar \
  package-air examples/hello.as4 build/hello.air path/to/signing-certificate.p12
```

The AIR descriptor always uses application ID `xyz.xdawnweb.actionscript4`.
`package-swz` runs the Haxe cache tool under `modules/haxe/src`; when running
outside the repository root, set `AS4_HAXE_SOURCE_PATH` to that directory.
The output SWF is standard AVM2 bytecode and Ruffle compatibility has not been
verified. The `.swz` output is an AS4 ZIP cache format containing a manifest,
SHA-256 digest, and the SWF; it is not Adobe's signed SWZ format and must be
extracted before a Ruffle player can open the SWF. AIR packaging requires an
external AIR SDK and PKCS#12 signing certificate. Set `AIR_SDK_HOME` to
the SDK root and `AS4_AIR_CERT_PASSWORD` for non-interactive CLI builds; the
interactive CLI prompts without echoing, and the IDE presents a password
prompt without storing it. ADT briefly receives the password as a process
argument during signing, so build only in a trusted local environment.

### Julia libraries and frameworks

Instantiate and precompile the Julia environment, then run its tests:

```sh
julia --project=modules/julia -e 'using Pkg; Pkg.instantiate(); Pkg.precompile()'
julia --project=modules/julia -e 'using Pkg; Pkg.test()'
```

Use the libraries from a Julia program with `--project=modules/julia` and
`using AS4Numerics`. To start the local service used by the geometry
workbench:

```sh
julia --project=modules/julia modules/julia/bin/as4-julia-service.jl
```

### Build the complete web IDE

With Java, Node.js, Haxe, and HaxeUI installed:

```sh
npm ci --prefix ide/theia
npm run build --prefix ide/theia
```

The Theia build compiles the HaxeUI webview, TypeScript extension, and IDE
bundles. Java, Haxe, and Julia checks are separate from the npm build; run the
commands in their sections above to verify all library modules. Julia is
needed at runtime for the geometry analysis and conversion service.

## Run a program

```sh
./mvnw -q -pl compiler/java -am package
java -jar compiler/java/target/as4-compiler-0.1.0-SNAPSHOT-all.jar run examples/hello.as4
```

Convert the supported ActionScript source subset (`var`/`const` declarations
and `trace(...)`) into validated AS4 source:

```sh
java -jar compiler/java/target/as4-compiler-0.1.0-SNAPSHOT-all.jar \
  convert-as examples/hello.as build/hello.as4
java -jar compiler/java/target/as4-compiler-0.1.0-SNAPSHOT-all.jar \
  check build/hello.as4
```

This is a constrained source converter, not a general AS2/AS3 compiler.

Check syntax and semantic rules without executing:

```sh
java -jar compiler/java/target/as4-compiler-0.1.0-SNAPSHOT-all.jar check examples/hello.as4
```

## Build and run the IDE

```sh
npm install --prefix ide/theia
npm run build:haxe-ui --prefix ide/theia
npm run build --prefix ide/theia
npm start --prefix ide/theia
```

Open `http://127.0.0.1:3000`, then open an `.as4` file. Or open the repository
root [index.html](index.html) in a browser; the `npm start` process must remain
running. The IDE provides language diagnostics, Java compiler commands, and
the HaxeUI mesh workbench. It also provides GUI file dialogs to package an
existing compiled SWF as SWC or framework source as FXPL. It targets the
browser; Electron packaging is not yet included.

The IDE defaults to English (United States). Use Theia's **Configure Display
Language** command to select English (United Kingdom), French (France/Canada),
Spanish (Spain/Mexico), Persian, or Arabic. Regional French and Spanish reuse
their base translations. Persian and Arabic set right-to-left page direction,
but Theia's untranslated workbench labels remain English.

## HaxeUI and Julia analysis

Install HaxeUI and start the Julia service in separate terminals:

```sh
haxelib install haxeui-core
haxelib install haxeui-html5
julia --project=modules/julia -e 'using Pkg; Pkg.test()'
julia --project=modules/julia -e 'using Pkg; Pkg.instantiate()'
julia --project=modules/julia modules/julia/bin/as4-julia-service.jl
```

In Theia, run `AS4: Open Geometry Workbench`, paste or edit Wavefront OBJ data,
and choose **Parse OBJ and analyze mesh**. Haxe parses and triangulates the
mesh, the TypeScript extension bridges it to Julia's loopback API, and the
analysis result is persisted in SQLite under `~/.as4/analysis.sqlite3`.
Choose **Convert OBJ to STL** to convert the same mesh through Julia into
ASCII STL. The Haxe core library can also write ASCII PLY.

AS4-to-SWF compilation and AIR SDK packaging are available for the supported
language subset; the IDE includes GUI commands for SWF, SWZ, and AIR builds.
Ruffle runtime validation and a high-level visual animation/game editor
remain incomplete. See the
[package format specification](specification/packages/formats.md) for exact
format and compatibility boundaries.

The Haxe OpenFL target is an optional scaffold for desktop UI and Flash-style
APIs; it is not binary compatibility with Adobe's AS3 libraries. Julia uses
AcceleratedKernels for numerical mesh operations, but only CPU execution is
tested. GPU support for AMD, NVIDIA, Apple, or other hardware requires separate
backend packages and hardware-specific validation. The AI algorithms and AS4
interoperability ABI are still future work.

The current prototype supports `let` and `const` declarations, `print`
statements, numeric/string/boolean literals, variable references, basic
arithmetic, primitive type inference, source-ordered name resolution, and
constant folding. Reassignment, functions, classes, modules, AS3 compatibility,
and a production runtime/backend are not implemented. The IDE does not yet
provide completion, navigation, refactoring, debugging, or a plugin trust
policy.

## Remaining roadmap

This repository is not yet a complete implementation of the build
specification. The following major areas remain:

- **Phase 4:** Production runtime, standard library, modules, I/O APIs, and
  async/concurrency.
- **Phase 5:** Electron packaging and IDE features beyond diagnostics and
  check/run commands.
- **Five-language architecture:** Java, TypeScript, Haxe, Julia, and F# have explicit, non-overlapping responsibilities. See [the architecture contract](docs/architecture/five-language-architecture.md).
- **Phase 6:** Formal Java/TypeScript/Haxe/Julia/F# interoperability, database integration, F# security-policy services, broader data/AI modules, and tested GPU backends.
- **Phase 7:** Haxe-based UI, rendering, animation, games, and full 3D support.
- **Phase 8:** AS3 compatibility analysis, migration/conversion tools, and
  release compatibility suites.

GPU, ARM, and platform support are not claimed until the corresponding
hardware/software combinations are built and tested.

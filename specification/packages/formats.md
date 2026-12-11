# AS4 package formats and build targets

## Library and framework distinction

A library exposes reusable APIs and lets its caller control execution. A
framework owns a lifecycle or control flow and calls application-provided
hooks. Library source is cataloged under `libraries/`; framework source is
cataloged under `frameworks/`.

## Source-preserving release policy

Every library release uses `.swc` and includes its source under `src/`.
Every framework release uses `.fxpl` and includes its source under `src/`.
This applies to existing and newly added packages. The packaging commands
require a non-empty source directory, recursively include its regular files,
and reject symbolic links; generated packages are release outputs, while the
editable source remains in the repository. A library does not become a valid
SWC merely by renaming or archiving its host-language sources: a compiled
`library.swf` and matching `catalog.xml` are required. Generated folders
named `.dart_tool`, `.git`, `node_modules`, and `target` are omitted from
source archives.

## SWC libraries

`.swc` follows the standard SWC archive layout and is a ZIP file containing:

- `library.swf`: an already compiled SWF library;
- `catalog.xml`: the compiler-generated SWC catalog;
- `src/`: source files supplied with the compiled library.

Create a package with:

```sh
java -jar compiler/java/target/as4-compiler-0.1.0-SNAPSHOT-all.jar \
  package-swc path/to/library.swf path/to/catalog.xml path/to/sources output.swc
```

The CLI delegates SWC archive creation to the Haxe packager in
`modules/haxe/src`. It validates the SWF signature and parses the catalog as
XML without DTDs or entities. The package includes source files recursively,
omits generated directories, and rejects symbolic links. It packages existing
build outputs; it does not compile Java, Haxe, Julia, or `.as4` sources into a
SWF. Source files are included for inspection and are not guaranteed to match
the supplied SWF. Haxe itself is required on `PATH` or through `HAXE_BIN`.

## FXPL frameworks

`.fxpl` is a project-specific format, not a pre-existing industry standard.
It is a 7-Zip archive using LZMA2 compression with:

- `fxpl.json`: format version, package name/version, kind, and source index;
- `src/`: the framework's original source files.

The 7-Zip archive is written directly by Apache Commons Compress; the build
does not depend on a system `7z` executable. The current implementation
successfully creates and tests this format, so no RAR fallback is needed.

Create a package with:

```sh
java -jar compiler/java/target/as4-compiler-0.1.0-SNAPSHOT-all.jar \
  package-fxpl framework-name 0.1.0 path/to/framework/sources output.fxpl
```

The IDE provides GUI commands for both package operations. Packages refuse
overwrite, reject symbolic links, and preserve the original source files.
To build FXPL releases for every framework source directory under
`frameworks/`, run:

```sh
scripts/package-frameworks.sh 0.1.0
```

The script writes one source-preserving `.fxpl` per framework directory to
`build/packages/frameworks/`. Pass a version and output directory to customize
the release, for example `scripts/package-frameworks.sh 1.0.0 build/release`.

## SWF, SWZ, and AIR targets

`compile-swf` transpiles the supported AS4 subset to Haxe and invokes the Haxe
SWF target. It emits standard SWF/AVM2 bytecode, not a new binary SWF version:
the `AS4` profile is descriptive metadata only. Ruffle compatibility is not
claimed until the generated SWF is exercised by a Ruffle runtime.

```sh
java -jar compiler/java/target/as4-compiler-0.1.0-SNAPSHOT.jar \
  compile-swf examples/hello.as4 build/hello.swf
```

The command requires Haxe on `PATH` or `HAXE_BIN` set to the Haxe executable.
It currently supports only the expressions and statements accepted by the
AS4 parser, and reports unsupported AS4 constructs rather than producing a
success-shaped fallback.

`package-swz` uses the Haxe implementation in `modules/haxe/src` to create an
AS4-specific cache archive. This is a ZIP containing `cache.json` and the
original SWF as `program.swf`; the manifest records the byte length and
SHA-256 digest.

```sh
java -jar compiler/java/target/as4-compiler-0.1.0-SNAPSHOT.jar \
  package-swz build/hello.swf build/hello.swz
```

Run the CLI from the repository root, or set `AS4_HAXE_SOURCE_PATH` to the
absolute `modules/haxe/src` directory. This project-defined `.swz` is not an
Adobe-signed runtime-shared-library cache and is not directly loadable by
Ruffle; unzip it and load its contained SWF instead.

`package-air` compiles the supported AS4 subset to SWF, creates an AIR
application descriptor, then invokes AIR SDK ADT to create and sign a desktop
`.air` package:

```sh
java -jar compiler/java/target/as4-compiler-0.1.0-SNAPSHOT-all.jar \
  package-air examples/hello.as4 build/hello.air path/to/signing-certificate.p12
```

The AIR application ID is fixed to `xyz.xdawnweb.actionscript4`.

Set `AIR_SDK_HOME` to an installed AIR SDK root (containing `bin/adt`) or
`AS4_ADT_BIN` to the ADT executable. The signing certificate must be a
PKCS#12 file. In an interactive terminal the CLI prompts for its password
without echoing it; non-interactive use must provide `AS4_AIR_CERT_PASSWORD`.
The IDE prompts for the password without saving it and uses the configured
`as4.airSdkPath` or inherited environment. ADT requires the password on its
command line while signing, so avoid running this with other untrusted local
users who can inspect process arguments. Use a valid signing certificate for
distribution; a self-signed certificate is suitable only for development.
On Windows, `AS4_ADT_BIN` must point to an executable ADT launcher; the
compiler does not invoke `.bat` files through a shell.

The repository does not bundle AIR SDKs, certificates, or credentials.
Packaging was not runtime-validated without an installed ADT and signing
certificate; AIR builds require those external dependencies.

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
`library.swf` and matching `catalog.xml` are required. SWC is always ZIP;
FXPL is always 7z/LZMA2. Generated folders
named `.dart_tool`, `.git`, `node_modules`, and `target` are omitted from
source archives.

# SWC libraries

`.swc` follows the standard SWC ZIP layout: `library.swf`, `catalog.xml`, and
source files under `src/`. The SWF and catalog must already have been
produced by a compatible compiler; AS4 packaging does not compile arbitrary
host-language source into ActionScript bytecode.

## FXPL frameworks

`.fxpl` is the AS4 framework package format. Every newly created `.fxpl` file is a 7-Zip container using the LZMA2
compression method (7z signature `37 7A BC AF 27 1C`). This is mandatory
for both the Haxe and Java packaging APIs; ZIP is not a valid output
container for FXPL. New packages use FXPL format version 2. The root
`fxpl.json` manifest records `formatVersion: 2`, `container: "7z"`,
`compression: "LZMA2"`, package name/version, framework kind, and the
source-file index. Framework source files are stored under `src/`.

Readers continue to accept older FXPL v1 7z/LZMA2 packages and transitional
ZIP archives created by earlier AS4 builds. Editing a legacy package rewrites
it as FXPL v2 in a 7z/LZMA2 container. All new package creation emits FXPL
v2 with 7z/LZMA2.

## Haxe package manager

The archive I/O, source indexing, manifest validation, package creation,
listing, extraction, source replacement, and source removal are implemented
in Haxe under `modules/haxe/src/as4/packaging/`. Java compiler commands
delegate package operations to this Haxe implementation. The Java library
packaging API also emits FXPL v2 7z/LZMA2 archives and writes the same
container/compression metadata to `fxpl.json`. SWC uses ZIP; FXPL uses 7z/LZMA2.

Create an FXPL framework package:

```sh
haxe -cp modules/haxe/src --run as4.packaging.PackageManagerMain create-fxpl framework-name 0.1.0 path/to/framework/sources output.fxpl
```

Create an SWC library package:

```sh
haxe -cp modules/haxe/src --run as4.packaging.PackageManagerMain create-swc path/to/library.swf path/to/catalog.xml path/to/sources output.swc
```

Inspect and edit either package:

```sh
haxe -cp modules/haxe/src --run as4.packaging.PackageManagerMain list output.swc
haxe -cp modules/haxe/src --run as4.packaging.PackageManagerMain validate output.fxpl
haxe -cp modules/haxe/src --run as4.packaging.PackageManagerMain extract output.fxpl src/Framework.as4 extracted.as4
haxe -cp modules/haxe/src --run as4.packaging.PackageManagerMain put output.fxpl src/Framework.as4 replacement.as4
haxe -cp modules/haxe/src --run as4.packaging.PackageManagerMain remove output.fxpl src/Obsolete.as4
```

FXPL creation and editing require the 7-Zip command-line tool; set `AS4_7Z_BIN` if its executable is not named `7z`. Java FXPL packaging also uses Apache Commons Compress with LZMA2 support. The package manager rejects unsafe archive paths, duplicate entries,
malformed manifests, invalid SWF signatures/catalogs, and attempts to remove
required SWC metadata. FXPL source edits refresh the manifest index. New
package creation refuses to overwrite an existing output. FXPL v2 is an
AS4-defined framework format, not a claim of compatibility with an
Adobe/Apache Flex project format.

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

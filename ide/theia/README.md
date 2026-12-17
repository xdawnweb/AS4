# Xdawn AS4 IDE (Eclipse Theia)

The end-user IDE is a TypeScript application built on Eclipse Theia. The
current application targets the browser so the Theia workbench and AS4
language support can be validated independently of Electron's native
packaging requirements. The same application configuration can later be
evaluated for Theia's Electron target.

The IDE includes F# tools for workspace inspection and security policy draft
generation. The Java compiler validates policy documents and uses Ed25519 to
sign XSPB bundles. Source drafts are editable in the IDE; signed binary
policies are immutable outputs and are never overwritten by the IDE commands.
The runtime must be given a trusted public key when verifying a bundle.

The Theia application includes a VS Code-compatible AS4 extension that:

- associates `.as4` files with the AS4 language;
- provides syntax highlighting for the current AS4 grammar;
- launches the Java LSP server and shows syntax/semantic diagnostics;
- provides `AS4: Check Current File` and `AS4: Run Current File` commands;
- provides a GUI command to compile the supported AS4 subset to a standard
  Haxe-generated SWF, another to create an AS4 SWZ cache, and a command to
  package/sign a desktop AIR application using an installed AIR SDK;
- provides GUI dialogs to package framework sources as `.fxpl` and an existing
  compiled SWF/catalog/source set as `.swc`;
- provides **AS4: Inspect Workspace (F#)** to summarize AS4 source files and
  library/framework package directories;
- provides IDE commands to create/edit XSP and XSPX policy sources, compile
  and sign policy layers as XSPB, add a new layer without overwriting the old
  bundle, and verify against the configured trusted public key;
- includes source files in both package formats and prompts for the AIR
  certificate password only when signing;
- embeds the shared HaxeUI geometry workbench and proxies its sample mesh
  analysis to the loopback Julia service.

## Display languages

The official English (United States) locale is the default. Use Theia's
**Configure Display Language** command from the Command Palette to select
English (United Kingdom), French (France), French (Canada), Spanish (Spain),
Spanish (Mexico), Persian, or Arabic. The Canadian French and Mexican Spanish
options reuse the corresponding French and Spanish Theia translations.
French (France) and Spanish (Spain) use the built-in French and Spanish
translation sets, respectively.

Persian and Arabic set the workbench document language and right-to-left
direction, but Theia 1.77.1 does not provide complete translations for those
locales; untranslated workbench text remains in English. English (United
Kingdom) is currently an English fallback, not a separately translated
workbench pack. English (United States) remains the default.

## Requirements

- Node.js 26.14.0
- Oracle JDK 25.0.5.0.3
- .NET 10 SDK to build the F# workspace tool and .NET 10 runtime to use the
  IDE's **AS4: Inspect Workspace (F#)** command
- network access for the initial npm dependency install

## Install, build, and run

From `ide/theia`:

```sh
npm install
npm run build:haxe-ui
npm run build
npm start
```

Building the HaxeUI webview requires Haxe 4.3.7+, `haxeui-core`, and
`haxeui-html5` (`haxelib install haxeui-core && haxelib install haxeui-html5`).

Open `http://127.0.0.1:3000` and open an `.as4` file. Alternatively, open the
repository-root [`index.html`](../../index.html) in a browser to show the
running IDE inside a simple web launcher. The launcher does not start the
backend; keep `npm start` running in a terminal.

The AS4 compiler and language server JARs are built from the repository's
Maven project and copied into the local extension directory by the build
script. The build also publishes the F# workspace-inspection tool beside them.
Generated binaries are not committed.

The SWF and SWZ commands require Haxe. For SWF compilation, the generated file
uses standard SWF/AVM2 format, but Ruffle compatibility is unverified. The
AS4-specific `.swz` is a ZIP cache, not Adobe's signed SWZ format, and is not
loaded directly by Ruffle. AIR packaging requires an external AIR SDK and
PKCS#12 signing certificate; configure `as4.airSdkPath` and select the
certificate when prompted. The password prompt is not persisted. The geometry
workbench accepts OBJ text, parses/triangulates it in Haxe,
and submits the mesh to Julia for surface-area analysis. Completion,
go-to-definition, rename, debugging, Electron packaging, a visual
animation/game editor, and a production extension security policy remain
future work. The Julia service must be started separately; see
[`modules/julia/README.md`](../../modules/julia/README.md).


## TypeScript's architectural ownership

TypeScript remains the implementation language for the Theia/VS Code-style
IDE, extension host, editor integration, language-client, web workbench and
browser tooling. Embedded HaxeUI views provide reusable cross-platform UI
components; they do not replace TypeScript's IDE orchestration or web layer.

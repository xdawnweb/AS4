# Xdawn ActionScript 4 (AS4)

**Languages:** [English](README.en.md) · [Français](README.fr.md) · [Deutsch](README.de.md) · [فارسی](README.fa.md) · [العربية](README.ar.md)

## Choose your language

Select a language to read the project overview. The English edition is the canonical, full technical README; the other editions provide localized introductions, project status, architecture links, build guidance, and roadmap summaries.

## Project overview

Xdawn ActionScript 4 (AS4) is an early-stage programming language project inspired by the ActionScript family. It aims to evolve the ActionScript ecosystem with a migration path; it is not currently a production compiler or a fully AS3-compatible runtime.

## Current implementation

- **Java:** lexer, parser, AST, diagnostics, command-line interface, interpreter foundations, semantic analysis, and source-located IR.
- **TypeScript:** Eclipse Theia browser IDE, AS4 language extension, and Java LSP integration.
- **Haxe:** geometry and mesh tools, animation/game-loop foundations, workbench components, and SWF packaging support.
- **Julia:** numerical mesh analysis and a local HTTP service with SQLite history. CPU execution is tested; GPU backends are not yet validated.
- **F#:** game-framework foundations and IDE workspace inspection utility. Security-policy services remain on the roadmap.
- **Packaging:** SWC, project-defined FXPL, AS4 SWZ cache, and AIR packaging workflows have documented format and compatibility boundaries.

## Documentation

- [Five-language architecture](docs/architecture/five-language-architecture.md)
- [Architecture overview](docs/architecture/overview.md)
- [Package format specification](specification/packages/formats.md)
- [Security policy specification](specification/security/policies.md)
- [Full English technical README](README.en.md)

## Build and test

From the repository root, run the standard Maven verification command:

```sh
./mvnw clean verify
```

The full IDE and optional modules require their own toolchains. See [README.en.md](README.en.md) for detailed prerequisites and commands.

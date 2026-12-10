# ADR 0001: Build the AS4 IDE on Eclipse Theia

- **Status:** Accepted
- **Date:** 2026-12-06

## Context

The initial build specification assigns the end-user IDE to TypeScript and
originally listed Electron as its desktop shell. The project requirement now selects Eclipse Theia as the foundation. The
current implementation includes a browser-targeted Theia application and a
VS Code-compatible AS4 extension; desktop packaging and richer IDE features
remain future work.

## Decision

Build the AS4 end-user IDE as a TypeScript application based on Eclipse Theia.
Use Theia's supported editor and extension architecture rather than building
a separate IDE shell around Monaco. Use Theia's Electron integration if a
desktop distribution is needed, and connect Java language services through
LSP. The specific Theia version, frontend extensions, Electron packaging,
security configuration, and browser/desktop distribution model will be
selected and tested when the IDE phase begins.

## Consequences

- Theia, rather than a bespoke Electron/React/Vue/Svelte application, is the
  framework decision for the end-user IDE.
- The IDE remains TypeScript-based and communicates with Java language
  services through an explicit protocol.
- This ADR does not add Theia or Electron dependencies to the compiler build.
- The current IDE is a browser-targeted prototype. Electron packaging and
  additional LSP features must be implemented and validated before claiming
  desktop IDE support.
- Security settings, extension trust boundaries, and supported platforms must
  be validated against the chosen Theia release before shipping.

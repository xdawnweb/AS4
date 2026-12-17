# Xdawn ActionScript 4 (AS4)

**Languages:** [English](README.en.md) · [Français](README.fr.md) · [Deutsch](README.de.md) · [فارسی](README.fa.md) · [العربية](README.ar.md)

## Überblick

Xdawn ActionScript 4 (AS4) ist ein Programmierprojekt in einem frühen Entwicklungsstadium, das von der ActionScript-Familie inspiriert ist. Ziel ist die Weiterentwicklung dieses Ökosystems mit einem Migrationspfad. Derzeit wird weder ein produktionsreifer Compiler noch eine vollständig AS3-kompatible Laufzeitumgebung beansprucht.

## Aktueller Stand

- **Java:** Lexer, Parser, AST, Diagnosemeldungen, Kommandozeile, Interpreter-Grundlagen, semantische Analyse und quellbezogene Intermediate Representation (IR).
- **TypeScript:** Eclipse-Theia-Browser-IDE, AS4-Spracherweiterung und Integration des Java Language Servers (LSP).
- **Haxe:** Geometrie- und Mesh-Werkzeuge, Grundlagen für Animation und Game-Loops, Workbench-Komponenten und SWF-Paketierung.
- **Julia:** Numerische Mesh-Analyse und lokaler HTTP-Dienst mit SQLite-Verlauf. Die CPU-Ausführung ist getestet; GPU-Backends sind noch nicht validiert.
- **F#:** Grundlagen eines Game-Frameworks und ein Werkzeug zur Prüfung des IDE-Arbeitsbereichs. Sicherheitsrichtliniendienste stehen noch auf der Roadmap.
- **Paketierung:** Workflows für SWC, das projektspezifische FXPL, den AS4-SWZ-Cache und AIR mit dokumentierten Format- und Kompatibilitätsgrenzen.

## Architektur und Dokumentation

- [Architektur mit fünf Sprachen](docs/architecture/five-language-architecture.md)
- [Architekturüberblick](docs/architecture/overview.md)
- [Paketformatspezifikation](specification/packages/formats.md)
- [Sicherheitsrichtlinienspezifikation](specification/security/policies.md)
- [Vollständige technische README auf Englisch](README.en.md)

## Build und Tests

Führen Sie im Stammverzeichnis des Repositorys den standardmäßigen Maven-Prüfbefehl aus:

```sh
./mvnw clean verify
```

Für den vollständigen IDE-Build und optionale Module werden zusätzlich die jeweiligen Toolchains benötigt. Voraussetzungen und detaillierte Befehle finden Sie in der [englischen technischen Anleitung](README.en.md).

## Roadmap

Eine produktionsreife Laufzeitumgebung, Standardbibliothek, Module, I/O-APIs, asynchrone Nebenläufigkeit, formale Interoperabilität der fünf Sprachen, F#-Sicherheitsdienste, validierte GPU-Backends, AS3-Migrationswerkzeuge und Kompatibilitätstests stehen noch aus. GPU- und Plattformunterstützung wird erst nach Tests auf den jeweiligen Hardware- und Softwarekonfigurationen zugesichert.

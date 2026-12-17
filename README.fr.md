# Xdawn ActionScript 4 (AS4)

**Languages:** [English](README.en.md) · [Français](README.fr.md) · [Deutsch](README.de.md) · [فارسی](README.fa.md) · [العربية](README.ar.md)

## Présentation

Xdawn ActionScript 4 (AS4) est un projet de langage de programmation en phase initiale, inspiré de la famille ActionScript. Il vise à faire évoluer cet écosystème et à proposer un parcours de migration. Le projet ne prétend pas encore fournir un compilateur de production ni un environnement d’exécution entièrement compatible avec AS3.

## État actuel

- **Java :** lexer, parseur, AST, diagnostics, interface en ligne de commande, bases d’interpréteur, analyse sémantique et représentation intermédiaire (IR) avec localisation dans le code source.
- **TypeScript :** IDE web Eclipse Theia, extension linguistique AS4 et intégration du serveur de langage Java (LSP).
- **Haxe :** géométrie, outils de maillage, bases pour l’animation et les boucles de jeu, composants de l’environnement de travail et prise en charge de l’empaquetage SWF.
- **Julia :** analyse numérique de maillages et service HTTP local avec historique SQLite. L’exécution CPU est testée ; les backends GPU ne sont pas encore validés.
- **F# :** bases d’un framework de jeu et utilitaire d’inspection de l’espace de travail IDE. Les services de politique de sécurité restent à développer.
- **Empaquetage :** workflows SWC, FXPL défini par le projet, cache AS4 SWZ et empaquetage AIR, avec des limites de format et de compatibilité documentées.

## Architecture et documentation

- [Architecture à cinq langages](docs/architecture/five-language-architecture.md)
- [Vue d’ensemble de l’architecture](docs/architecture/overview.md)
- [Spécification des formats de packages](specification/packages/formats.md)
- [Spécification des politiques de sécurité](specification/security/policies.md)
- [README technique complet en anglais](README.en.md)

## Compilation et tests

Depuis la racine du dépôt, la commande standard de vérification Maven est :

```sh
./mvnw clean verify
```

La compilation complète de l’IDE et des modules facultatifs nécessite également leurs chaînes d’outils respectives. Consultez le [guide technique anglais](README.en.md) pour connaître les prérequis et les commandes détaillées.

## Feuille de route

Le runtime de production, la bibliothèque standard, les modules, les API d’E/S, la concurrence asynchrone, l’interopérabilité formelle entre les cinq langages, les services de sécurité F#, les backends GPU validés, les outils de migration AS3 et les suites de compatibilité restent à réaliser. Les capacités GPU et multiplateformes ne sont annoncées comme prises en charge qu’après validation sur les configurations matérielles et logicielles concernées.

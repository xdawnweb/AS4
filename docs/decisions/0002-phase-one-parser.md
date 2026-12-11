# ADR 0002: Use a hand-written parser for the Phase 1 prototype

- **Status:** Accepted for Phase 1 only
- **Date:** 2026-12-06

## Context

The project needs a small, testable lexer and parser before production language
design decisions are complete. The initial grammar is limited to declarations,
printing, literals, names, and arithmetic expressions. ANTLR remains a
candidate for a later grammar expansion.

## Decision

Implement a hand-written Java lexer and recursive-descent parser for the
Phase 1 grammar. Keep the grammar in `specification/grammar/as4.ebnf` as the
syntax reference and test the parser against its supported constructs and
diagnostic behavior.

## Consequences

- The initial compiler has no parser-generator dependency.
- Grammar changes must update the EBNF and focused parser tests together.
- This decision does not select the parser technology for the production
  compiler; ANTLR and other options remain open for evaluation.

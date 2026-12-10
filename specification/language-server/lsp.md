# AS4 language-server prototype contract

The initial server communicates over LSP JSON-RPC on standard input and
standard output. It supports:

- initialization and shutdown;
- opening, full-content changes, and closing of documents;
- syntax and Phase 2 semantic diagnostics using the shared Java compiler.

Only implemented capabilities are advertised. Diagnostics currently report
the first compiler diagnostic in each document. Completion, go-to-definition,
rename, formatting, debug integration, and incremental synchronization are
deferred rather than represented as empty or success-shaped features.

# AS4 language server

This Java module implements the first LSP endpoint for the AS4 compiler. It
shares the compiler's lexer, parser, and semantic analyzer, and sends
source-located diagnostics for open and changed documents.

Build and test from the repository root:

```sh
./mvnw -pl language-server/java -am clean verify
```

The runnable shaded server JAR is
`target/as4-language-server-0.1.0-SNAPSHOT-all.jar`. It uses standard input
and output for LSP JSON-RPC; do not attach terminal logging to standard output.
Only initialization, shutdown, full document synchronization, and diagnostics
are implemented.

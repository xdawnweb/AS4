# AS4 language server

The Java language server uses the Language Server Protocol over standard
input/output. Its first capability is full-document synchronization and
syntax/semantic diagnostics using the same compiler service as the CLI.

The server does not write logs or other text to standard output. Diagnostics
are source-located and cleared when a document is closed. Completion,
definition navigation, rename, formatting, and debugging are not advertised
until implemented and tested.

Build the server with `./mvnw -pl language-server/java -am package`. Its
shaded JAR can be launched with:

```sh
java -jar language-server/java/target/as4-language-server-0.1.0-SNAPSHOT-all.jar
```

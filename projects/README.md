# AS4 project entry points

This folder contains IDE-facing project descriptors. They reference the source already present in the repository; they do not copy or fork the compiler, libraries, or framework code.

## 1. Visual Studio

Open **[AS4.VisualStudio.sln](AS4.VisualStudio.sln)**.

The solution contains:
- `AS4.Workspace.fsproj`, a Visual Studio entry project that links to the existing F# workspace-inspection tool in `ide/fsharp/As4.Workspace/Program.fs`.
- The existing F# game framework and its smoke-test project under `frameworks/fsharp/`.

The F# projects target .NET 11. The repository-level `global.json` selects SDK 11.0.100. Build from the repository root:

```sh
dotnet build projects/AS4.VisualStudio.sln
```

To run the workspace utility:

```sh
dotnet run --project projects/AS4.Workspace.fsproj -- inspect .
```

## 2. Apache NetBeans

Open the Maven project at **[netbeans/pom.xml](netbeans/pom.xml)**.

This entry POM groups the existing Java modules:
- `libraries/java`
- `frameworks/java`
- `compiler/java`
- `language-server/java`

The original root `pom.xml` remains the canonical full-repository Maven build. The NetBeans POM is a Java-focused entry point for the modules above. From the repository root, build those modules with:

```sh
./mvnw -f projects/netbeans/pom.xml verify
```

On Windows, use `mvnw.cmd -f projects/netbeans/pom.xml verify`.

## 3. Haxe build

`AS4.Haxe.Tests.hxml` is the current Haxe compiler configuration. It includes the existing Haxe module, library, framework, and test source paths.

Run it from this `projects/` directory with Haxe 4.3.7 or newer:

```sh
haxe AS4.Haxe.Tests.hxml
```

The configuration uses `--interp`, so the test entry point is interpreted rather than emitted as a standalone executable.

## 4. Legacy Haxe project

`AS4.Haxe.hxproj` is included for HaxeDevelop/FlashDevelop installations that still use the legacy XML project format. It points to the same Haxe sources and invokes the HXML build file.

Prefer `.hxml` for current Haxe command-line builds. The `.hxproj` file is retained as a compatibility-oriented IDE descriptor; it is not a Visual Studio or NetBeans native project.

## Scope

These descriptors expose the repository's existing Java, F#, and Haxe source trees. They do not claim that Visual Studio or NetBeans natively compile every language in the repository. TypeScript/Theia, Julia, and other host-language modules continue to use their own toolchains as documented in the root README.

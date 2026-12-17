# AS4 Web build

The web IDE is a combined application, not two unrelated demos:

- **Frontend:** the Next.js application in `build/web/nextjs`, written in TypeScript. It provides the browser shell, source editor and Java/Julia console UI.
- **IDE foundation:** the actual AS4 browser workbench in `ide/theia`, including its TypeScript language extension, Java LSP/compiler commands, HaxeUI workbench and F# workspace tool. The web pipeline builds it and can embed its URL through `NEXT_PUBLIC_AS4_THEIA_URL`.
- **Backend:** `build/web/aspnetcore/As4.WebHost`, written in F#, ASP.NET Core 10. It exposes the `/api` endpoints consumed by Next.js, invokes the existing Java AS4 compiler, and checks the existing Julia analysis service.
- **Libraries/frameworks:** native host-language projects under the repository's `libraries/` and `frameworks/` folders are built/tested with their respective toolchains. They are not all transpiled to JavaScript or ActionScript.

## Local build

From the repository root:

```sh
./mvnw --batch-mode clean verify
dotnet build ide/fsharp/As4.Workspace/As4.Workspace.fsproj -c Release
dotnet build frameworks/fsharp/tests/As4.GameFramework.Tests.fsproj -c Release
haxelib install haxeui-core
haxelib install haxeui-html5
npm ci --prefix ide/theia
npm run build --prefix ide/theia
cd build/web/nextjs
npm install
npm run typecheck
npm run build
```

The static Next.js files are written to `build/web/nextjs/out/`.

## F# web host

```sh
dotnet publish build/web/aspnetcore/As4.WebHost/As4.WebHost.fsproj -c Release -o build/web/artifacts/api
```

Set `AS4_WORKSPACE` to the repository root. Set `AS4_ALLOWED_ORIGINS` to the browser application's origin(s). The host expects the shaded Java compiler JAR at `compiler/java/target/as4-compiler-0.1.0-SNAPSHOT-all.jar` (or `AS4_COMPILER_JAR`). The Julia status endpoint checks the existing loopback analysis service at `AS4_JULIA_HEALTH_URL` (default `http://127.0.0.1:8765/v1/health`).

Julia is the numerical/geometry analysis toolchain, not an AS4 source compiler. The service intentionally does not execute arbitrary Julia code submitted by a browser.

## Deployment boundaries

GitHub Pages can serve the static Next.js export and custom-domain CNAME, but it cannot run ASP.NET Core, the Java compiler, Julia, or the Theia server process. The workflow therefore deploys the static frontend and also publishes server/IDE build artifacts. For a fully interactive public IDE, deploy the ASP.NET Core host, Java compiler, Julia service and Theia server on a .NET/Node/Java/Julia-capable host, then set the Next.js API/IDE URLs at build time. Do not expose the compiler API publicly without authentication, rate limiting, and OS/container isolation.

The custom-domain marker is at the repository root in `CNAME`. DNS must be configured at the domain provider and GitHub Pages must use the Actions deployment source.

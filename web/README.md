# AS4 Web build

The web application is split into two deployment targets:

- `nextjs/`: TypeScript + Next.js static-export frontend, published to GitHub Pages.
- `aspnetcore/As4.WebHost`: F# + ASP.NET Core API host for a machine/container that can run .NET 10 and the Java compiler. It is not deployed to GitHub Pages.

The current IDE source is `ide/theia` (Eclipse Theia, browser target). The pipeline builds it and stages its server distribution beside the API package; a real browser IDE session needs the server process, not only static HTML. Java compiler and the current Julia analysis module are built/validated with their native toolchains. Host-language libraries and frameworks are tested in the same CI job; they are not all converted into JavaScript.

## Local frontend

```sh
cd web/nextjs
npm install
npm run build
```

The static output is written to `web/nextjs/out`.

## API host

```sh
dotnet publish web/aspnetcore/As4.WebHost/As4.WebHost.fsproj -c Release -o build/web-server/api
```

Set `AS4_WORKSPACE` to the checked-out repository root and `AS4_ALLOWED_ORIGINS` to a comma-separated origin allowlist. Do not expose compiler endpoints to untrusted users without authentication, rate limiting, and process/container isolation. Julia raw code execution is intentionally disabled.

## Domain

GitHub Pages custom domain is stored in `CNAME`. DNS at the domain provider must point to the GitHub Pages host; this repository cannot change DNS records at Open-Domains.

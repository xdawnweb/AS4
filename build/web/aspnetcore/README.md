# AS4 ASP.NET Core host

F# / .NET 10 minimal API for the web IDE. Build with `dotnet publish As4.WebHost.fsproj -c Release`.

The Java console endpoint writes a temporary `.as4` file and invokes the repository's shaded compiler JAR. The Julia endpoint is informational only; use the existing Julia analysis service API rather than executing arbitrary submitted Julia source.

Before public deployment, add user authentication, request quotas, isolated workspaces, and an allowlisted command model. Never run this service with elevated OS permissions.

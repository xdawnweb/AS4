open System
open System.Diagnostics
open System.IO
open System.Net.Http
open System.Text.Json.Serialization
open System.Threading.Tasks
open Microsoft.AspNetCore.Builder
open Microsoft.AspNetCore.Http
open Microsoft.Extensions.DependencyInjection
open Microsoft.Extensions.Hosting

type ConsoleRequest =
    { [<JsonPropertyName("action")>] Action: string
      [<JsonPropertyName("source")>] Source: string }

let runProcess (fileName: string) (arguments: string list) (workingDirectory: string) =
    task {
        let start = ProcessStartInfo(fileName)
        start.WorkingDirectory <- workingDirectory
        start.RedirectStandardOutput <- true
        start.RedirectStandardError <- true
        start.UseShellExecute <- false
        start.CreateNoWindow <- true
        for argument in arguments do
            start.ArgumentList.Add(argument)

        use childProcess = new Process(StartInfo = start)
        if not (childProcess.Start()) then
            return (1, "", "Process could not be started.")
        else
            use timeout = new Threading.CancellationTokenSource(TimeSpan.FromSeconds(30.0))
            let stdout = childProcess.StandardOutput.ReadToEndAsync()
            let stderr = childProcess.StandardError.ReadToEndAsync()
            try
                do! childProcess.WaitForExitAsync(timeout.Token)
                let! output = stdout
                let! error = stderr
                return (childProcess.ExitCode, output, error)
            with :? OperationCanceledException ->
                try childProcess.Kill(true) with _ -> ()
                return (124, "", "Compiler childProcess exceeded the 30-second execution limit.")
    }

let getWorkspaceRoot () =
    let configured = Environment.GetEnvironmentVariable("AS4_WORKSPACE")
    if String.IsNullOrWhiteSpace(configured) then
        invalidOp "Set AS4_WORKSPACE to the checked-out AS4 repository root."
    let root = Path.GetFullPath(configured)
    if not (Directory.Exists(root)) then
        invalidOp $"AS4_WORKSPACE does not exist: {root}"
    root

let main =
    let builder = WebApplication.CreateBuilder()

    builder.Services.AddCors(fun options ->
        options.AddDefaultPolicy(fun policy ->
            let configured = Environment.GetEnvironmentVariable("AS4_ALLOWED_ORIGINS")
            let origins =
                if String.IsNullOrWhiteSpace(configured) then
                    [| "https://xdawnweb.github.io" |]
                else
                    configured.Split(',', StringSplitOptions.RemoveEmptyEntries ||| StringSplitOptions.TrimEntries)
            policy.WithOrigins(origins).AllowAnyHeader().AllowAnyMethod() |> ignore)) |> ignore

    let app = builder.Build()
    app.UseCors() |> ignore

    app.MapGet("/api/health", Func<IResult>(fun () ->
        Results.Ok {| status = "ok"; service = "AS4 ASP.NET Core"; version = "0.2.0" |})) |> ignore

    app.MapPost("/api/analysis/mesh", Func<HttpRequest, Task<IResult>>(fun request ->
        task {
            use reader = new StreamReader(request.Body)
            let! body = reader.ReadToEndAsync()
            if body.Length = 0 || body.Length > 2_000_000 then
                return Results.BadRequest {| error = "Mesh JSON payload is required and must be at most 2 MB." |}
            else
                let configured = Environment.GetEnvironmentVariable("AS4_JULIA_ANALYSIS_URL")
                let url =
                    if String.IsNullOrWhiteSpace(configured) then
                        "http://127.0.0.1:8765/v1/mesh/analyze"
                    else configured
                use client = new HttpClient()
                client.Timeout <- TimeSpan.FromSeconds(15.0)
                use payload = new StringContent(body, System.Text.Encoding.UTF8, "application/json")
                try
                    let! response = client.PostAsync(url, payload)
                    let! responseBody = response.Content.ReadAsStringAsync()
                    if response.IsSuccessStatusCode then
                        return Results.Content(responseBody, "application/json")
                    else
                        return Results.Problem("Julia analysis service returned " + string (int response.StatusCode) + ": " + responseBody, statusCode = 503)
                with error ->
                    return Results.Problem("Julia analysis service is unavailable: " + error.Message, statusCode = 503)
        })) |> ignore

    app.MapPost("/api/console/{tool}", Func<string, ConsoleRequest, Task<IResult>>(fun tool request ->
        task {
            if isNull request.Source || request.Source.Length > 200000 then
                return Results.BadRequest {| error = "Source is required and must be at most 200 KB." |}
            elif request.Action <> "check" && request.Action <> "run" && request.Action <> "info" then
                return Results.BadRequest {| error = "Unsupported console action." |}
            else
                let root =
                    try getWorkspaceRoot()
                    with error -> ""
                if String.IsNullOrEmpty(root) then
                    return Results.Problem("AS4_WORKSPACE is not configured for the web host.", statusCode = 503)
                elif tool = "java" then
                    let configuredJar = Environment.GetEnvironmentVariable("AS4_COMPILER_JAR")
                    let jar =
                        if String.IsNullOrWhiteSpace(configuredJar) then
                            Path.Combine(root, "compiler", "java", "target", "as4-compiler-0.1.0-SNAPSHOT-all.jar")
                        else Path.GetFullPath(configuredJar)
                    if not (File.Exists(jar)) then
                        return Results.Problem("AS4 Java compiler JAR is not built on this server.", statusCode = 503)
                    else
                        let temp = Path.Combine(Path.GetTempPath(), "as4-" + Guid.NewGuid().ToString("N") + ".as4")
                        try
                            do! File.WriteAllTextAsync(temp, request.Source)
                            let arguments =
                                match request.Action with
                                | "info" -> [ "-jar"; jar ]
                                | action -> [ "-jar"; jar; action; temp ]
                            let! (code, output, error) = runProcess "java" arguments root
                            return Results.Ok {| exitCode = code; output = output + error |}
                        finally
                            if File.Exists(temp) then File.Delete(temp)
                elif tool = "julia" then
                    let serviceUrl =
                        let configured = Environment.GetEnvironmentVariable("AS4_JULIA_HEALTH_URL")
                        if String.IsNullOrWhiteSpace(configured) then
                            "http://127.0.0.1:8765/v1/health"
                        else configured
                    if request.Action <> "info" then
                        return Results.BadRequest {| error = "Julia is the numerical analysis service, not an AS4 source compiler. Use the Julia analysis workbench commands." |}
                    else
                        use client = new HttpClient()
                        client.Timeout <- TimeSpan.FromSeconds(5.0)
                        try
                            let! response = client.GetAsync(serviceUrl)
                            let! body = response.Content.ReadAsStringAsync()
                            if response.IsSuccessStatusCode then
                                return Results.Ok {| exitCode = 0; output = body |}
                            else
                                return Results.Problem("Julia analysis service returned " + string (int response.StatusCode) + ": " + body, statusCode = 503)
                        with error ->
                            return Results.Problem("Julia analysis service is unavailable: " + error.Message, statusCode = 503)
                else
                    return Results.NotFound()
        })) |> ignore

    app.Run()
    0

[<EntryPoint>]
let entry _ = main

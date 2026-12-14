open System
open System.Diagnostics
open System.IO
open System.Text.Json.Serialization
open Microsoft.AspNetCore.Builder
open Microsoft.AspNetCore.Http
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
        for argument in arguments do start.ArgumentList.Add(argument)
        use process = new Process(StartInfo = start)
        let started = process.Start()
        if not started then return (1, "", "Process could not be started.")
        else
            let stdout = process.StandardOutput.ReadToEndAsync()
            let stderr = process.StandardError.ReadToEndAsync()
            do! process.WaitForExitAsync()
            let! output = stdout
            let! error = stderr
            return (process.ExitCode, output, error)
    }

let main =
    let builder = WebApplication.CreateBuilder()
    builder.Services.AddCors(fun options ->
        options.AddDefaultPolicy(fun policy ->
            let origins = Environment.GetEnvironmentVariable("AS4_ALLOWED_ORIGINS")
            if String.IsNullOrWhiteSpace(origins) then
                policy.WithOrigins("https://actionscript4.localplayer.dev") |> ignore
            else
                policy.WithOrigins(origins.Split(',', StringSplitOptions.RemoveEmptyEntries)) |> ignore
            policy.AllowAnyHeader().AllowAnyMethod() |> ignore)) |> ignore
    let app = builder.Build()
    app.UseCors() |> ignore

    app.MapGet("/api/health", Func<IResult>(fun () -> Results.Ok {| status = "ok"; service = "AS4 ASP.NET Core"; version = "0.1.0" |})) |> ignore

    app.MapPost("/api/console/{tool}", Func<string, ConsoleRequest, Task<IResult>>(fun tool request ->
        task {
            if isNull request.Source || request.Source.Length > 200000 then
                return Results.BadRequest {| error = "Source is required and must be at most 200 KB." |}
            elif request.Action <> "check" && request.Action <> "run" && request.Action <> "info" then
                return Results.BadRequest {| error = "Unsupported console action." |}
            else
                let root = Environment.GetEnvironmentVariable("AS4_WORKSPACE") |> fun value -> if String.IsNullOrWhiteSpace(value) then Directory.GetCurrentDirectory() else value
                if tool = "java" then
                    let jar = Path.Combine(root, "compiler", "java", "target", "as4-compiler-0.1.0-SNAPSHOT-all.jar")
                    if not (File.Exists(jar)) then return Results.Problem("AS4 Java compiler JAR is not built on this server.", statusCode = 503)
                    else
                        let temp = Path.Combine(Path.GetTempPath(), "as4-" + Guid.NewGuid().ToString("N") + ".as4")
                        try
                            do! File.WriteAllTextAsync(temp, request.Source)
                            let command = if request.Action = "info" then "help" else request.Action
                            let code, output, error = if command = "help" then
                                runProcess "java" [ "-jar"; jar ] root
                            else runProcess "java" [ "-jar"; jar; command; temp ] root
                            let! result = code |> ignore; Task.FromResult(Results.Ok {| exitCode = code; output = output + error |} :> IResult)
                            return result
                        finally
                            if File.Exists(temp) then File.Delete(temp)
                elif tool = "julia" then
                    let juliaProject = Path.Combine(root, "modules", "julia")
                    let juliaScript = Path.Combine(root, "modules", "julia", "bin", "as4-julia-service.jl")
                    if request.Action = "info" then
                        return Results.Ok {| exitCode = 0; output = "Julia analysis module: " + juliaProject + Environment.NewLine + "Start the analysis service with julia --project=modules/julia modules/julia/bin/as4-julia-service.jl" |}
                    elif not (File.Exists(juliaScript)) then return Results.Problem("Julia analysis service script is missing.", statusCode = 503)
                    else
                        let temp = Path.Combine(Path.GetTempPath(), "as4-" + Guid.NewGuid().ToString("N") + ".jl")
                        try
                            do! File.WriteAllTextAsync(temp, request.Source)
                            let code, output, error = runProcess "julia" [ "--project=" + juliaProject; temp ] root
                            return Results.Ok {| exitCode = code; output = output + error |}
                        finally
                            if File.Exists(temp) then File.Delete(temp)
                else return Results.NotFound()
        }) :> Task<IResult>) |> ignore

    app.Run()
    0

[<EntryPoint>]
let entry _ = main
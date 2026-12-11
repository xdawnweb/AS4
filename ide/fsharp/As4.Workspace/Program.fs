open System
open System.Collections.Generic
open System.IO
open System.Text.Json

type WorkspaceReport =
    { WorkspaceRoot: string
      As4SourceFiles: int
      LibraryPackages: int
      FrameworkPackages: int
      HasTheiaIde: bool }

let excludedDirectoryNames =
    set [ ".git"; ".theia"; "build"; "dist"; "node_modules"; "target" ]

let countFilesWithExtension root extension =
    let pending = Stack<string>()
    pending.Push(root)
    let mutable count = 0

    while pending.Count > 0 do
        let current = pending.Pop()

        for file in Directory.EnumerateFiles(current) do
            if String.Equals(Path.GetExtension(file), extension, StringComparison.OrdinalIgnoreCase) then
                count <- count + 1

        for directory in Directory.EnumerateDirectories(current) do
            let attributes = File.GetAttributes(directory)

            if (attributes &&& FileAttributes.ReparsePoint) = enum 0
               && not (excludedDirectoryNames.Contains(Path.GetFileName(directory))) then
                pending.Push(directory)

    count

let countImmediateDirectories path =
    if Directory.Exists(path) then
        Directory.EnumerateDirectories(path) |> Seq.length
    else
        0

let inspectWorkspace workspacePath =
    if String.IsNullOrWhiteSpace(workspacePath) then
        invalidArg (nameof workspacePath) "Workspace path must not be empty."

    let root = Path.GetFullPath(workspacePath)

    if not (Directory.Exists(root)) then
        invalidArg (nameof workspacePath) $"Workspace directory does not exist: {root}"

    let libraries = Path.Combine(root, "libraries")
    let frameworks = Path.Combine(root, "frameworks")
    let theiaPackage = Path.Combine(root, "ide", "theia", "package.json")

    { WorkspaceRoot = root
      As4SourceFiles = countFilesWithExtension root ".as4"
      LibraryPackages = countImmediateDirectories libraries
      FrameworkPackages = countImmediateDirectories frameworks
      HasTheiaIde = File.Exists(theiaPackage) }

let createPolicyTemplate (format: string) (level: string) (id: string) (description: string) =
    let safeId = System.Text.RegularExpressions.Regex("^[A-Za-z][A-Za-z0-9._-]{0,79}$")
    if not (safeId.IsMatch(id)) then
        invalidArg (nameof id) "Policy ID must contain 1-80 safe identifier characters."
    if String.IsNullOrWhiteSpace(description) || description.Length > 256 then
        invalidArg (nameof description) "Policy description must contain 1-256 characters."

    let policyLevel, rules =
        match level with
        | "basic" ->
            "basic",
            {| requireSignedArtifacts = false
               allowExternalNetwork = true
               allowNativeExtensions = false
               requireSafeXml = true
               maxArtifactBytes = 268435456L |}
        | "elevated" ->
            "elevated",
            {| requireSignedArtifacts = true
               allowExternalNetwork = false
               allowNativeExtensions = false
               requireSafeXml = true
               maxArtifactBytes = 67108864L |}
        | "strict" ->
            "strict",
            {| requireSignedArtifacts = true
               allowExternalNetwork = false
               allowNativeExtensions = false
               requireSafeXml = true
               maxArtifactBytes = 16777216L |}
        | _ -> invalidArg (nameof level) "Security level must be basic, elevated, or strict."

    match format with
    | "xsp" ->
        let document =
            {| format = "Xdawn Security Policy"
               version = 1
               id = id
               level = policyLevel
               description = description
               rules = rules |}
        let options = JsonSerializerOptions(WriteIndented = true)
        JsonSerializer.Serialize(document, options)
    | "xspx" ->
        let escaped = System.Security.SecurityElement.Escape(description)
        $"""<?xml version="1.0" encoding="UTF-8"?>
<xspx format="Advanced Xdawn Security Policy" version="1">
  <policy id="{id}" level="{policyLevel}" description="{escaped}">
    <rules requireSignedArtifacts="{rules.requireSignedArtifacts.ToString().ToLowerInvariant()}" allowExternalNetwork="{rules.allowExternalNetwork.ToString().ToLowerInvariant()}"
           allowNativeExtensions="{rules.allowNativeExtensions.ToString().ToLowerInvariant()}" requireSafeXml="{rules.requireSafeXml.ToString().ToLowerInvariant()}" maxArtifactBytes="{rules.maxArtifactBytes}"/>
  </policy>
</xspx>
"""
    | _ -> invalidArg (nameof format) "Policy template format must be xsp or xspx."

let printUsage () =
    eprintfn "Usage: as4-workspace inspect <workspace-directory> | policy-template <xsp|xspx> <level> <id> <description>"

[<EntryPoint>]
let main args =
    match args with
    | [| "inspect"; workspacePath |] ->
        try
            let report = inspectWorkspace workspacePath
            let options = JsonSerializerOptions(PropertyNamingPolicy = JsonNamingPolicy.CamelCase, WriteIndented = true)
            printfn "%s" (JsonSerializer.Serialize(report, options))
            0
        with
        | :? ArgumentException as error ->
            eprintfn "as4-workspace: %s" error.Message
            1
        | :? IOException as error ->
            eprintfn "as4-workspace: unable to inspect workspace: %s" error.Message
            1
        | :? UnauthorizedAccessException as error ->
            eprintfn "as4-workspace: access denied while inspecting workspace: %s" error.Message
            1
    | [| "policy-template"; format; level; id; description |] ->
        try
            printfn "%s" (createPolicyTemplate format level id description)
            0
        with
        | :? ArgumentException as error ->
            eprintfn "as4-workspace: %s" error.Message
            1
    | _ ->
        printUsage ()
        2

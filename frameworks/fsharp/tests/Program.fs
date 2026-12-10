open System
open As4.Framework.Game

let assertEqual expected actual label =
    if expected <> actual then
        failwith $"Failed: {label}; expected {expected}, got {actual}"

let assertNear expected actual label =
    if abs (expected - actual) > 1e-10 then
        failwith $"Failed: {label}; expected {expected}, got {actual}"

type TestApplication(events: ResizeArray<string>) =
    interface IGameApplication with
        member _.Initialize() = events.Add("initialize")
        member _.Update(delta) =
            assertNear 0.1 delta "fixed update duration"
            events.Add("update")
        member _.Render(alpha) =
            if alpha < 0.0 || alpha >= 1.0 then failwith "Interpolation alpha out of range"
            events.Add("render")
        member _.Shutdown() = events.Add("shutdown")

let events = ResizeArray<string>()
let framework = GameFramework(TestApplication(events), 0.1, 0.5, 2)
framework.Start()
let result = framework.Tick(0.35)
assertEqual 2 result.Updates "maximum fixed updates per frame"
assertNear 0.1 result.DroppedSeconds "dropped simulation time"
assertNear 0.5 result.InterpolationAlpha "interpolation alpha"
framework.Stop()
assertEqual Stopped framework.State "stopped state"
assertEqual "initialize,update,update,render,shutdown" (String.Join(",", events)) "application lifecycle"

printfn "F# game framework tests passed."

namespace As4.Framework.Game

open System

type GameState =
    | Created
    | Running
    | Failed
    | Stopped

type FrameResult =
    { Updates: int
      InterpolationAlpha: float
      DroppedSeconds: float }

type IGameApplication =
    abstract Initialize: unit -> unit
    abstract Update: fixedDeltaSeconds: float -> unit
    abstract Render: interpolationAlpha: float -> unit
    abstract Shutdown: unit -> unit

type GameFramework(application: IGameApplication, stepSeconds: float, maxFrameSeconds: float, maxUpdatesPerFrame: int) =
    let mutable state = Created
    let mutable accumulator = 0.0

    do
        if isNull (box application) then
            invalidArg (nameof application) "Game application must not be null."
        if not (Double.IsFinite stepSeconds) || stepSeconds <= 0.0 then
            invalidArg (nameof stepSeconds) "Step duration must be finite and positive."
        if not (Double.IsFinite maxFrameSeconds) || maxFrameSeconds < stepSeconds then
            invalidArg (nameof maxFrameSeconds) "Maximum frame duration must be finite and at least one step."
        if maxUpdatesPerFrame <= 0 then
            invalidArg (nameof maxUpdatesPerFrame) "Maximum updates per frame must be positive."

    member _.State = state

    member _.Start() =
        if state <> Created then
            invalidOp "Game framework can only be started once."
        try
            application.Initialize()
            state <- Running
        with _ ->
            state <- Failed
            reraise()

    member _.Tick(frameSeconds: float) =
        if state <> Running then
            invalidOp "Game framework is not running."
        if not (Double.IsFinite frameSeconds) || frameSeconds < 0.0 then
            invalidArg (nameof frameSeconds) "Frame duration must be finite and non-negative."

        try
            let acceptedFrame = min frameSeconds maxFrameSeconds
            let mutable droppedSeconds = frameSeconds - acceptedFrame
            accumulator <- accumulator + acceptedFrame
            let mutable updates = 0

            while accumulator >= stepSeconds && updates < maxUpdatesPerFrame do
                application.Update(stepSeconds)
                accumulator <- accumulator - stepSeconds
                updates <- updates + 1

            if accumulator >= stepSeconds then
                let droppedSteps = floor (accumulator / stepSeconds)
                let dropped = droppedSteps * stepSeconds
                accumulator <- accumulator - dropped
                droppedSeconds <- droppedSeconds + dropped

            let alpha = accumulator / stepSeconds
            application.Render(alpha)
            { Updates = updates
              InterpolationAlpha = alpha
              DroppedSeconds = droppedSeconds }
        with _ ->
            state <- Failed
            reraise()

    member _.Stop() =
        if state <> Running then
            invalidOp "Game framework is not running."
        try
            application.Shutdown()
            state <- Stopped
        with _ ->
            state <- Failed
            reraise()

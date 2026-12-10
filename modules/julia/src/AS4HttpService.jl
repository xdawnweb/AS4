const DEFAULT_SERVICE_HOST = "127.0.0.1"
const DEFAULT_SERVICE_PORT = 8765

function _json_response(status::Integer, value; origin::Union{Nothing,AbstractString} = nothing)
    headers = ["Content-Type" => "application/json; charset=utf-8"]
    if origin !== nothing
        push!(headers, "Access-Control-Allow-Origin" => origin)
        push!(headers, "Vary" => "Origin")
    end
    return HTTP.Response(status, headers, JSON.json(value))
end

function _allowed_origin(request::HTTP.Request)
    origin = HTTP.header(request, "Origin", nothing)
    origin === nothing && return nothing
    origin in ("http://127.0.0.1:3000", "http://localhost:3000") || return false
    return origin
end

function _read_mesh_request(request::HTTP.Request)
    payload = JSON.parse(String(request.body))
    haskey(payload, "vertices") && haskey(payload, "faces") ||
        throw(ArgumentError("request must include vertices and faces arrays"))

    raw_vertices = payload["vertices"]
    raw_faces = payload["faces"]
    raw_vertices isa AbstractVector || throw(ArgumentError("vertices must be an array"))
    raw_faces isa AbstractVector || throw(ArgumentError("faces must be an array"))

    vertices = Matrix{Float64}(undef, 3, length(raw_vertices))
    for (column, vertex) in enumerate(raw_vertices)
        vertex isa AbstractVector && length(vertex) == 3 ||
            throw(ArgumentError("each vertex must contain exactly three coordinates"))
        for row in 1:3
            coordinate = Float64(vertex[row])
            isfinite(coordinate) || throw(ArgumentError("vertex coordinates must be finite"))
            vertices[row, column] = coordinate
        end
    end

    faces = Matrix{Int}(undef, 3, length(raw_faces))
    for (column, face) in enumerate(raw_faces)
        face isa AbstractVector && length(face) == 3 ||
            throw(ArgumentError("each face must contain exactly three one-based indices"))
        for row in 1:3
            index = face[row]
            index isa Integer || throw(ArgumentError("face indices must be integers"))
            faces[row, column] = index
        end
    end
    return vertices, faces
end

function _handle_request(request::HTTP.Request, store::AnalysisStore)
    path = HTTP.URI(request.target).path
    origin = _allowed_origin(request)
    origin === false && return _json_response(403, Dict("error" => "origin is not allowed"))
    if request.method == "OPTIONS" &&
        path in ("/v1/health", "/v1/mesh/analyze", "/v1/mesh/convert")
        origin === nothing &&
            return _json_response(403, Dict("error" => "origin header required"))
        return HTTP.Response(204, [
            "Access-Control-Allow-Origin" => origin,
            "Access-Control-Allow-Methods" => "GET, POST, OPTIONS",
            "Access-Control-Allow-Headers" => "Content-Type",
            "Vary" => "Origin",
        ])
    end
    if request.method == "GET" && path == "/v1/health"
        return _json_response(200, (status = "ok", engine = "Julia/KernelAbstractions");
            origin)
    end
    if request.method == "POST" && path == "/v1/mesh/analyze"
        try
            vertices, faces = _read_mesh_request(request)
            area = mesh_surface_area(vertices, faces)
            result = (
                vertexCount = size(vertices, 2),
                triangleCount = size(faces, 2),
                surfaceArea = area,
            )
            input = (vertices = vertices', faces = faces')
            run_id = record_analysis!(store, "mesh-surface-area", "cpu", input, result)
            return _json_response(200, (runId = run_id, backend = "cpu", result = result);
                origin)
        catch error
            if error isa ArgumentError || error isa DimensionMismatch
                return _json_response(400, Dict("error" => sprint(showerror, error)); origin)
            end
            rethrow()
        end
    end
    if request.method == "POST" && path == "/v1/mesh/convert"
        try
            payload = JSON.parse(String(request.body))
            format = get(payload, "format", nothing)
            format isa AbstractString ||
                throw(ArgumentError("format must be either 'obj' or 'stl'"))
            raw_faces = get(payload, "faces", nothing)
            raw_faces isa AbstractVector ||
                throw(ArgumentError("faces must be an array"))
            length(raw_faces) <= 10_000 ||
                throw(ArgumentError("conversion is limited to 10,000 triangles per request"))
            vertices, faces = _read_mesh_request(request)
            content = if format == "obj"
                mesh_to_obj(vertices, faces)
            elseif format == "stl"
                mesh_to_ascii_stl(vertices, faces)
            else
                throw(ArgumentError("format must be either 'obj' or 'stl'"))
            end
            return _json_response(200, (format = format, content = content); origin)
        catch error
            if error isa ArgumentError || error isa DimensionMismatch
                return _json_response(400, Dict("error" => sprint(showerror, error)); origin)
            end
            rethrow()
        end
    end
    return _json_response(404, Dict("error" => "route not found"); origin)
end

"""
    start_service(; host=127.0.0.1, port=8765, database_path=...)

Start the local Julia analysis API. It intentionally binds to loopback only.
"""
function start_service(;
    host::AbstractString = DEFAULT_SERVICE_HOST,
    port::Integer = DEFAULT_SERVICE_PORT,
    database_path::AbstractString = get(
        ENV,
        "AS4_DB_PATH",
        joinpath(homedir(), ".as4", "analysis.sqlite3"),
    ),
)
    host in ("127.0.0.1", "localhost", "::1") ||
        throw(ArgumentError("service host must be a loopback address"))
    1 <= port <= 65535 || throw(ArgumentError("port must be between 1 and 65535"))
    store = open_analysis_store(database_path)
    handler = request -> _handle_request(request, store)
    try
        HTTP.serve(handler, host, port; verbose = -1)
    finally
        close_analysis_store(store)
    end
end

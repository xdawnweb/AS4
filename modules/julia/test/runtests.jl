using Test
using LinearAlgebra
using DBInterface
using HTTP
using JSON
using SQLite
using AS4Numerics

@testset "AS4 CPU numerical module" begin
    @testset "least squares" begin
        matrix = [1.0 1.0; 1.0 2.0; 1.0 3.0]
        target = [3.0, 5.0, 7.0]
        solution = least_squares(matrix, target)
        @test solution ≈ [1.0, 2.0]
        @test norm(matrix * solution - target) < 1e-12
        @test_throws DimensionMismatch least_squares(ones(2, 2), ones(3))
        @test_throws ArgumentError least_squares(ones(0, 2), Float64[])
        @test_throws ArgumentError least_squares([NaN 1.0], [1.0])
    end

    @testset "gradient descent" begin
        target = [2.0, -3.0]
        objective(x) = sum(abs2, x .- target) / 2
        gradient(x) = x .- target
        result = gradient_descent(objective, gradient, zeros(2);
            learning_rate = 0.2, max_iterations = 1000, tolerance = 1e-7)
        @test result.converged
        @test result.minimizer ≈ target atol = 1e-6
        @test result.minimum < 1e-12
        @test result.iterations > 0

        limited = gradient_descent(objective, gradient, zeros(2);
            max_iterations = 0, tolerance = 0)
        @test !limited.converged
        @test limited.iterations == 0
        @test_throws ArgumentError gradient_descent(objective, gradient, zeros(2);
            learning_rate = 0)
        @test_throws DimensionMismatch gradient_descent(objective, _ -> [1.0], zeros(2))
        @test_throws DomainError gradient_descent(_ -> Inf, gradient, zeros(2))
    end

    @testset "numerical utilities" begin
        x = [-2.0, -1.0, 0.0, 1.0, 2.0]
        y = 1 .+ 2 .* x .+ 3 .* x .^ 2
        coefficients = polynomial_fit(x, y, 2)
        @test coefficients ≈ [1.0, 2.0, 3.0]

        objective(point) = point[1]^2 + 3 * point[2]^2
        gradient = finite_difference_gradient(objective, [2.0, -1.0])
        @test gradient ≈ [4.0, -6.0] atol = 1e-6
        @test_throws ArgumentError polynomial_fit([1.0], [1.0], -1)
        @test_throws DimensionMismatch polynomial_fit([1.0, 2.0], [1.0], 0)
        @test_throws ArgumentError finite_difference_gradient(objective, Float64[])
    end

    @testset "AcceleratedKernels mesh operations" begin
        vertices = [0.0 1 0; 0 0 1; 0 0 0]
        faces = reshape([1, 2, 3], 3, 1)
        transform = [
            1.0 0 0 2
            0 1 0 3
            0 0 1 4
            0 0 0 1
        ]
        @test transform_vertices(vertices, transform) ≈ vertices .+ reshape([2, 3, 4], 3, 1)
        @test mesh_surface_area(vertices, faces) ≈ 0.5
        @test mesh_surface_area(vertices, Matrix{Int}(undef, 3, 0)) == 0
        @test_throws DimensionMismatch transform_vertices(ones(2, 3), transform)
        @test_throws DimensionMismatch mesh_surface_area(vertices, ones(Int, 2, 1))
        @test_throws ArgumentError mesh_surface_area(vertices, reshape([1, 2, 4], 3, 1))
    end

    @testset "AcceleratedKernels parallel mesh operations" begin
        vertices = [0.0 1 0; 0 0 1; 0 0 0]
        faces = repeat(reshape([1, 2, 3], 3, 1), 1, 256)
        transform = [
            1.0 0 0 2
            0 1 0 3
            0 0 1 4
            0 0 0 1
        ]

        @test mesh_surface_area(vertices, faces) ≈ 128.0
        transformed = transform_vertices(repeat(vertices, 1, 128), transform)
        expected = repeat(vertices .+ reshape([2, 3, 4], 3, 1), 1, 128)
        @test transformed ≈ expected
    end

    @testset "3D mesh conversion" begin
        vertices = [0.0 1 0; 0 0 1; 0 0 0]
        faces = reshape([1, 2, 3], 3, 1)
        obj = mesh_to_obj(vertices, faces)
        stl = mesh_to_ascii_stl(vertices, faces; name = "triangle")
        @test occursin("v 1 0 0", obj)
        @test occursin("f 1 2 3", obj)
        @test occursin("solid triangle", stl)
        @test occursin("facet normal 0 0 1", stl)
        @test_throws ArgumentError mesh_to_ascii_stl(vertices, reshape([1, 1, 2], 3, 1))
        @test_throws ArgumentError mesh_to_ascii_stl(vertices, faces; name = "bad name")
    end

    @testset "local analysis HTTP API and SQLite history" begin
        mktempdir() do directory
            store = AS4Numerics.open_analysis_store(joinpath(directory, "analysis.sqlite3"))
            try
                health = AS4Numerics._handle_request(HTTP.Request("GET", "/v1/health"), store)
                @test health.status == 200
                @test JSON.parse(String(health.body))["status"] == "ok"

                payload = JSON.json(Dict(
                    "vertices" => [[0, 0, 0], [1, 0, 0], [0, 1, 0]],
                    "faces" => [[1, 2, 3]],
                ))
                request = HTTP.Request("POST", "/v1/mesh/analyze",
                    ["Content-Type" => "application/json"], Vector{UInt8}(codeunits(payload)))
                response = AS4Numerics._handle_request(request, store)
                result = JSON.parse(String(response.body))
                @test response.status == 200
                @test result["result"]["surfaceArea"] ≈ 0.5
                @test result["result"]["triangleCount"] == 1
                @test result["backend"] == "cpu"
                @test result["runId"] == 1

                malformed = HTTP.Request("POST", "/v1/mesh/analyze",
                    ["Content-Type" => "application/json"], UInt8[0x7b])
                @test AS4Numerics._handle_request(malformed, store).status == 400
                preflight = HTTP.Request("OPTIONS", "/v1/mesh/analyze",
                    ["Origin" => "http://127.0.0.1:3000"], UInt8[])
                @test AS4Numerics._handle_request(preflight, store).status == 204
                blocked_origin = HTTP.Request("POST", "/v1/mesh/analyze",
                    ["Origin" => "https://example.invalid"], Vector{UInt8}(codeunits(payload)))
                @test AS4Numerics._handle_request(blocked_origin, store).status == 403
                @test AS4Numerics._handle_request(
                    HTTP.Request("GET", "/unknown"), store).status == 404

                conversion_payload = JSON.json(Dict(
                    "format" => "stl",
                    "vertices" => [[0, 0, 0], [1, 0, 0], [0, 1, 0]],
                    "faces" => [[1, 2, 3]],
                ))
                conversion_request = HTTP.Request("POST", "/v1/mesh/convert",
                    ["Content-Type" => "application/json"], Vector{UInt8}(codeunits(conversion_payload)))
                conversion_response = AS4Numerics._handle_request(conversion_request, store)
                conversion = JSON.parse(String(conversion_response.body))
                @test conversion_response.status == 200
                @test conversion["format"] == "stl"
                @test occursin("solid as4_mesh", conversion["content"])

                oversized_payload = JSON.json(Dict(
                    "format" => "obj",
                    "vertices" => [[0, 0, 0], [1, 0, 0], [0, 1, 0]],
                    "faces" => [fill([1, 2, 3], 10_001)...],
                ))
                oversized_request = HTTP.Request("POST", "/v1/mesh/convert",
                    ["Content-Type" => "application/json"], Vector{UInt8}(codeunits(oversized_payload)))
                @test AS4Numerics._handle_request(oversized_request, store).status == 400

                unsupported_payload = JSON.json(Dict(
                    "format" => "fbx",
                    "vertices" => [[0, 0, 0], [1, 0, 0], [0, 1, 0]],
                    "faces" => [[1, 2, 3]],
                ))
                unsupported_request = HTTP.Request("POST", "/v1/mesh/convert",
                    ["Content-Type" => "application/json"], Vector{UInt8}(codeunits(unsupported_payload)))
                @test AS4Numerics._handle_request(unsupported_request, store).status == 400
                @test length(collect(DBInterface.execute(store.database,
                    "SELECT id FROM analysis_runs"))) == 1
            finally
                AS4Numerics.close_analysis_store(store)
            end
        end
    end
end

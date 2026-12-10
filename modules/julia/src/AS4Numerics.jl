module AS4Numerics

using LinearAlgebra
using AcceleratedKernels
using KernelAbstractions
using Dates
using Printf
using HTTP
using JSON
using SQLite
using DBInterface

export least_squares, gradient_descent, finite_difference_gradient, polynomial_fit
export transform_vertices, mesh_surface_area, mesh_to_obj, mesh_to_ascii_stl, start_service

"""
    least_squares(A, b)

Return the floating-point least-squares solution to `A * x ≈ b` using Julia's
standard linear algebra routines.
"""
function least_squares(A::AbstractMatrix{<:Real}, b::AbstractVector{<:Real})
    size(A, 1) == length(b) ||
        throw(DimensionMismatch("A must have one row per element of b"))
    size(A, 1) > 0 && size(A, 2) > 0 ||
        throw(ArgumentError("A must have at least one row and one column"))

    matrix = Matrix{Float64}(A)
    target = Vector{Float64}(b)
    all(isfinite, matrix) || throw(ArgumentError("A must contain only finite values"))
    all(isfinite, target) || throw(ArgumentError("b must contain only finite values"))

    return matrix \ target
end

"""
    gradient_descent(f, gradient, initial; learning_rate=0.1,
                     max_iterations=1000, tolerance=1e-8)

Minimize a real-valued objective with fixed-step gradient descent. Returns a
named tuple containing the final minimizer, objective value, update count, and
whether the infinity norm of the gradient reached `tolerance`.
"""
function gradient_descent(
    f,
    gradient,
    initial::AbstractVector{<:Real};
    learning_rate::Real = 0.1,
    max_iterations::Integer = 1000,
    tolerance::Real = 1e-8,
)
    isfinite(learning_rate) && learning_rate > 0 ||
        throw(ArgumentError("learning_rate must be finite and positive"))
    max_iterations >= 0 ||
        throw(ArgumentError("max_iterations must be non-negative"))
    isfinite(tolerance) && tolerance >= 0 ||
        throw(ArgumentError("tolerance must be finite and non-negative"))
    !isempty(initial) || throw(ArgumentError("initial must not be empty"))

    x = Float64.(initial)
    all(isfinite, x) || throw(ArgumentError("initial must contain only finite values"))
    step_size = Float64(learning_rate)
    threshold = Float64(tolerance)
    value = _objective(f, x)

    for iteration in 0:max_iterations
        g = _gradient(gradient, x)
        if norm(g, Inf) <= threshold
            return (minimizer = x, minimum = value, iterations = iteration, converged = true)
        end
        if iteration == max_iterations
            return (minimizer = x, minimum = value, iterations = iteration, converged = false)
        end

        x .-= step_size .* g
        all(isfinite, x) || throw(DomainError(x, "gradient descent produced non-finite parameters"))
        value = _objective(f, x)
    end

    error("unreachable gradient descent state")
end

function _objective(f, x::Vector{Float64})
    value = Float64(f(copy(x)))
    isfinite(value) || throw(DomainError(value, "objective must return a finite real value"))
    return value
end

function _gradient(gradient, x::Vector{Float64})
    result = gradient(copy(x))
    result isa AbstractVector ||
        throw(ArgumentError("gradient must return a vector"))
    length(result) == length(x) ||
        throw(DimensionMismatch("gradient length must match the parameter vector"))
    values = Float64.(result)
    all(isfinite, values) || throw(DomainError(values, "gradient must be finite"))
    return values
end

"""
    finite_difference_gradient(f, x; step=sqrt(eps(Float64)))

Estimate the gradient of a scalar objective with centered finite differences.
"""
function finite_difference_gradient(
    f,
    x::AbstractVector{<:Real};
    step::Real = sqrt(eps(Float64)),
)
    isfinite(step) && step > 0 ||
        throw(ArgumentError("step must be finite and positive"))
    !isempty(x) || throw(ArgumentError("x must not be empty"))
    point = Float64.(x)
    all(isfinite, point) || throw(ArgumentError("x must contain only finite values"))

    result = similar(point)
    for index in eachindex(point)
        delta = Float64(step) * max(abs(point[index]), 1.0)
        upper = copy(point)
        lower = copy(point)
        upper[index] += delta
        lower[index] -= delta
        high = _objective(f, upper)
        low = _objective(f, lower)
        result[index] = (high - low) / (2 * delta)
    end
    all(isfinite, result) || throw(DomainError(result, "estimated gradient must be finite"))
    return result
end

"""
    polynomial_fit(x, y, degree)

Fit a polynomial by least squares and return coefficients in ascending-power
order: `c[1] + c[2]x + c[3]x^2 + ...`.
"""
function polynomial_fit(
    x::AbstractVector{<:Real},
    y::AbstractVector{<:Real},
    degree::Integer,
)
    degree >= 0 || throw(ArgumentError("degree must be non-negative"))
    length(x) == length(y) || throw(DimensionMismatch("x and y must have equal lengths"))
    length(x) > degree || throw(ArgumentError("polynomial fit needs more samples than its degree"))
    abscissas = Float64.(x)
    ordinates = Float64.(y)
    all(isfinite, abscissas) || throw(ArgumentError("x must contain only finite values"))
    all(isfinite, ordinates) || throw(ArgumentError("y must contain only finite values"))

    design = Matrix{Float64}(undef, length(abscissas), degree + 1)
    for row in eachindex(abscissas)
        design[row, 1] = 1
        for column in 2:(degree + 1)
            design[row, column] = design[row, column - 1] * abscissas[row]
        end
    end
    return least_squares(design, ordinates)
end

"""
    transform_vertices(vertices, transform)

Apply a 4×4 affine transform to a 3×N vertex matrix using the
AcceleratedKernels backend associated with `vertices`. CPU arrays use its
threaded CPU backend; device arrays can use a compatible GPU backend loaded by
the caller.
"""
function transform_vertices(
    vertices::AbstractMatrix{T},
    transform::AbstractMatrix{T},
) where {T<:AbstractFloat}
    size(vertices, 1) == 3 ||
        throw(DimensionMismatch("vertices must have shape 3×N"))
    size(transform) == (4, 4) ||
        throw(DimensionMismatch("transform must have shape 4×4"))

    output = similar(vertices, T, size(vertices))
    count = size(vertices, 2)
    if count > 0
        backend = AcceleratedKernels.get_backend(vertices)
        backend_transform = similar(vertices, T, (4, 4))
        copyto!(backend_transform, transform)
        AcceleratedKernels.foreachindex(axes(vertices, 2); backend) do column
            x = vertices[1, column]
            y = vertices[2, column]
            z = vertices[3, column]
            output[1, column] =
                backend_transform[1, 1] * x + backend_transform[1, 2] * y +
                backend_transform[1, 3] * z + backend_transform[1, 4]
            output[2, column] =
                backend_transform[2, 1] * x + backend_transform[2, 2] * y +
                backend_transform[2, 3] * z + backend_transform[2, 4]
            output[3, column] =
                backend_transform[3, 1] * x + backend_transform[3, 2] * y +
                backend_transform[3, 3] * z + backend_transform[3, 4]
        end
        synchronize(backend)
    end
    return output
end

"""
    mesh_surface_area(vertices, faces)

Compute the total area of a triangle mesh using AcceleratedKernels.
`vertices` is 3×N and `faces` is 3×M with one-based indices. The backend is
selected from `vertices`; compatible device arrays can be supplied by callers.
"""
function mesh_surface_area(
    vertices::AbstractMatrix{T},
    faces::AbstractMatrix{<:Integer},
) where {T<:AbstractFloat}
    size(vertices, 1) == 3 ||
        throw(DimensionMismatch("vertices must have shape 3×N"))
    size(faces, 1) == 3 ||
        throw(DimensionMismatch("faces must have shape 3×M"))
    if !isempty(faces)
        minimum(faces) >= 1 && maximum(faces) <= size(vertices, 2) ||
            throw(ArgumentError("face indices must refer to existing one-based vertices"))
    end

    isempty(faces) && return zero(T)

    backend = AcceleratedKernels.get_backend(vertices)
    backend_faces = similar(vertices, eltype(faces), size(faces))
    copyto!(backend_faces, faces)
    areas = similar(vertices, T, size(faces, 2))
    AcceleratedKernels.foreachindex(axes(faces, 2); backend) do face
        first = backend_faces[1, face]
        second = backend_faces[2, face]
        third = backend_faces[3, face]

        abx = vertices[1, second] - vertices[1, first]
        aby = vertices[2, second] - vertices[2, first]
        abz = vertices[3, second] - vertices[3, first]
        acx = vertices[1, third] - vertices[1, first]
        acy = vertices[2, third] - vertices[2, first]
        acz = vertices[3, third] - vertices[3, first]

        cross_x = aby * acz - abz * acy
        cross_y = abz * acx - abx * acz
        cross_z = abx * acy - aby * acx
        areas[face] = sqrt(cross_x * cross_x + cross_y * cross_y + cross_z * cross_z) / 2
    end
    synchronize(backend)
    return sum(areas)
end

"""
    mesh_to_obj(vertices, faces)

Serialize a 3×N vertex matrix and a 3×M one-based face matrix as Wavefront OBJ.
"""
function mesh_to_obj(
    vertices::AbstractMatrix{<:Real},
    faces::AbstractMatrix{<:Integer},
)
    _validate_mesh_arrays(vertices, faces)
    output = IOBuffer()
    for column in axes(vertices, 2)
        @printf(output, "v %.17g %.17g %.17g\n",
            vertices[1, column], vertices[2, column], vertices[3, column])
    end
    for column in axes(faces, 2)
        @printf(output, "f %d %d %d\n",
            faces[1, column], faces[2, column], faces[3, column])
    end
    return String(take!(output))
end

"""
    mesh_to_ascii_stl(vertices, faces; name="as4_mesh")

Serialize a triangle mesh as ASCII STL. Degenerate triangles are rejected
because they do not have a defined unit normal.
"""
function mesh_to_ascii_stl(
    vertices::AbstractMatrix{<:Real},
    faces::AbstractMatrix{<:Integer};
    name::AbstractString = "as4_mesh",
)
    _validate_mesh_arrays(vertices, faces)
    occursin(r"^[A-Za-z0-9_.-]{1,80}$", name) ||
        throw(ArgumentError("STL name may contain only letters, digits, dot, underscore, and hyphen"))
    output = IOBuffer()
    println(output, "solid ", name)
    for column in axes(faces, 2)
        a = Float64.(vertices[:, faces[1, column]])
        b = Float64.(vertices[:, faces[2, column]])
        c = Float64.(vertices[:, faces[3, column]])
        normal = cross(b - a, c - a)
        magnitude = norm(normal)
        isfinite(magnitude) && magnitude > 0 ||
            throw(ArgumentError("cannot convert a degenerate triangle to STL"))
        normal ./= magnitude
        @printf(output, "  facet normal %.17g %.17g %.17g\n", normal...)
        println(output, "    outer loop")
        for vertex in (a, b, c)
            @printf(output, "      vertex %.17g %.17g %.17g\n", vertex...)
        end
        println(output, "    endloop\n  endfacet")
    end
    println(output, "endsolid ", name)
    return String(take!(output))
end

function _validate_mesh_arrays(vertices::AbstractMatrix{<:Real}, faces::AbstractMatrix{<:Integer})
    size(vertices, 1) == 3 || throw(DimensionMismatch("vertices must have shape 3×N"))
    size(faces, 1) == 3 || throw(DimensionMismatch("faces must have shape 3×M"))
    all(isfinite, vertices) || throw(ArgumentError("vertices must contain only finite coordinates"))
    if !isempty(faces)
        minimum(faces) >= 1 && maximum(faces) <= size(vertices, 2) ||
            throw(ArgumentError("face indices must refer to existing one-based vertices"))
    end
    return nothing
end

include("AnalysisStore.jl")
include("AS4HttpService.jl")

end

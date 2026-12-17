# Julia analysis service

`AS4Numerics` provides:

- `least_squares(A, b)` solves an overdetermined or underdetermined real linear
  system using `LinearAlgebra`.
- `gradient_descent(f, gradient, initial; ...)` runs fixed-step gradient
  descent and returns its minimizer, objective value, iteration count, and
  convergence status. Invalid dimensions and non-finite values are reported
  as errors.
- `finite_difference_gradient(f, x; step=...)` estimates gradients using
  centered finite differences.
- `polynomial_fit(x, y, degree)` fits polynomial coefficients by least squares.
- `transform_vertices(vertices, transform)` applies 4×4 affine transforms to
  3D vertex arrays with AcceleratedKernels.
- `mesh_surface_area(vertices, faces)` computes triangle-mesh surface area
  with AcceleratedKernels.
- `mesh_to_obj(vertices, faces)` and `mesh_to_ascii_stl(vertices, faces)`
  convert validated triangle data to Wavefront OBJ and ASCII STL.

## Test and run

```sh
julia --project=modules/julia -e 'using Pkg; Pkg.instantiate()'
julia --project=modules/julia -e 'using Pkg; Pkg.test()'
julia --project=modules/julia modules/julia/bin/as4-julia-service.jl
```

The local service binds to `127.0.0.1:8765` and records requests/results in
`~/.as4/analysis.sqlite3`. Override its port/database with `AS4_JULIA_PORT`
and `AS4_DB_PATH`. The Theia TypeScript extension calls this API from the
HaxeUI geometry workbench; it only accepts loopback HTTP URLs and the service
allows only the local Theia origin for browser requests.
The `/v1/mesh/convert` route accepts the same vertices/faces arrays as the
analysis endpoint and a format of `obj` or `stl`. The HaxeUI workbench
currently converts pasted OBJ meshes to ASCII STL through this API.
ASCII STL conversion rejects degenerate triangles; output is returned as text
for copying from the workbench. Conversion requests are limited to 10,000
triangles to bound response size.

The AcceleratedKernels CPU backend is used for parallel vertex transforms and
mesh-area computation and is covered by the CPU tests. AcceleratedKernels also
supports ARM64 CPU execution. The Julia project declares these optional GPU
backend packages: `CUDA.jl`, `OpenCL.jl`, `AMDGPU.jl`, `oneAPI.jl`, and
`Metal.jl`. They are not installed by default because they require different
GPU vendors, operating systems, drivers, and device runtimes.

In the Julia environment used by an application or service, add only the
backend(s) available on that machine. For example:

```sh
julia --project=modules/julia -e 'using Pkg; Pkg.add("CUDA")'
```

Replace those package names with the supported choice for the target device:
`OpenCL`, `AMDGPU`, `oneAPI`, or `Metal`. The existing
`transform_vertices` and `mesh_surface_area` use the backend associated with
their input device arrays; callers are responsible for creating and providing
those arrays. CPU behavior is tested; vendor GPU backends still require
hardware-specific validation before being considered supported.

For example, after installing `CUDA.jl` on a supported NVIDIA system, pass
device arrays to the existing functions:

```julia
using AS4Numerics
using CUDA

vertices = CuArray([0.0 1 0; 0 0 1; 0 0 0])
faces = reshape([1, 2, 3], 3, 1)
area = mesh_surface_area(vertices, faces)
```

Equivalent calls can use device arrays from OpenCL.jl, AMDGPU.jl, oneAPI.jl,
or Metal.jl when the package, driver, operating system, and device are
compatible. These hardware-specific calls have not been tested in this
repository.

ARM64 CPU execution uses Julia's ARM64 runtime and AcceleratedKernels'
portable CPU backend, which lists aarch64 among its supported CPU targets.
ARM GPU acceleration can use OpenCL only where a compatible device and vendor
driver are available; there is no single Julia package for every ARM GPU.
ARM hardware targets still require native testing. This module provides
numerical geometry functionality, not an AI model/runtime.

These Julia APIs are currently used by the Julia service and Julia projects;
the AS4 compiler does not yet support importing or calling Julia packages from
`.as4` source files.


## Julia's architectural ownership

Julia remains AS4's scientific/numerical and accelerator-compute language:
advanced math, optimization, analysis/data services, mesh workloads, and the
planned AI/ML and GPU compute layer. The current repository provides
CPU-tested numerical and geometry functions plus a local HTTP service.
NVIDIA CUDA, AMDGPU, Apple Metal, OpenCL and oneAPI are optional backend
directions, not claims of currently validated GPU support. Julia does not
replace Java's compiler/runtime or F#'s planned .NET policy services.

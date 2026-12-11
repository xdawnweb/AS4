# AS4 Source Manifest

`AS4SourceManifest` is a standalone Julia library for validating and
deterministically ordering AS/AS4 build artifact metadata. It is an optional
build-time utility and is not loaded by the AS4 compiler or runtime.

Run its tests from the repository root:

```sh
julia --project=libraries/julia -e 'using Pkg; Pkg.test()'
```

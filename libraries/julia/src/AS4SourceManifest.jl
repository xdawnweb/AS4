module AS4SourceManifest

export SourceArtifact, create_manifest

const FORMATS = Set(["as", "as4", "swc", "fxpl", "swf", "swz", "air"])
const PLATFORMS = Set(["windows", "macos", "linux", "android"])
const ARCHITECTURES = Set(["x64", "arm64", "arm32"])

struct SourceArtifact
    platform::String
    architecture::String
    format::String
    output::String

    function SourceArtifact(platform, architecture, format, output)
        platform in PLATFORMS || throw(ArgumentError("unsupported platform: $platform"))
        architecture in ARCHITECTURES || throw(ArgumentError("unsupported architecture: $architecture"))
        normalized_format = lowercase(String(format))
        normalized_format in FORMATS || throw(ArgumentError("unsupported artifact format: $format"))
        normalized_output = String(output)
        _validate_output_path(normalized_output)
        return new(String(platform), String(architecture), normalized_format, normalized_output)
    end
end

function _validate_output_path(path::String)
    isempty(path) && throw(ArgumentError("output path must not be empty"))
    occursin('\\', path) && throw(ArgumentError("output path must use POSIX separators"))
    startswith(path, '/') && throw(ArgumentError("output path must be relative"))
    segments = split(path, '/')
    any(segment -> isempty(segment) || segment == "." || segment == "..", segments) &&
        throw(ArgumentError("output path must not contain empty, dot, or parent segments"))
    return nothing
end

function create_manifest(artifacts)
    records = collect(artifacts)
    all(record -> record isa SourceArtifact, records) ||
        throw(ArgumentError("manifest entries must be SourceArtifact values"))
    seen = Set{String}()
    for record in records
        key = lowercase(record.output)
        key in seen && throw(ArgumentError("duplicate output path: $(record.output)"))
        push!(seen, key)
    end
    sort!(records; by = record -> lowercase(record.output))
    return Tuple(records)
end

end

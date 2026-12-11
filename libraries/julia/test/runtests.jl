using Test
using AS4SourceManifest

@testset "AS4 source and build manifest" begin
    as_source = SourceArtifact("linux", "x64", "as", "sources/Main.as")
    as4_source = SourceArtifact("linux", "x64", "AS4", "sources/Main.as4")
    manifest = create_manifest([as4_source, as_source])

    @test [artifact.output for artifact in manifest] == ["sources/Main.as", "sources/Main.as4"]
    @test_throws ArgumentError SourceArtifact("linux", "x64", "as4", "../Main.as4")
    @test_throws ArgumentError SourceArtifact("linux", "x64", "unknown", "out.bin")
    @test_throws ArgumentError create_manifest([as_source, as_source])
end

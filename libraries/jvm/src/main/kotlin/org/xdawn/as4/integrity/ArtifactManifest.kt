package org.xdawn.as4.integrity

import java.nio.file.Path

data class ArtifactRecord(
    val name: String,
    val sha256: String,
) {
    init {
        require(name.isNotBlank() && Path.of(name).fileName.toString() == name) {
            "Artifact name must be a non-empty file name"
        }
        require(sha256.matches(Regex("[a-f0-9]{64}"))) {
            "Artifact digest must be a lowercase SHA-256 value"
        }
    }
}

/** Kotlin manifest helpers built on the Java streaming digest implementation. */
object ArtifactManifest {
    @JvmStatic
    fun record(file: Path): ArtifactRecord {
        val normalized = file.toAbsolutePath().normalize()
        return ArtifactRecord(
            name = normalized.fileName.toString(),
            sha256 = Sha256.of(normalized),
        )
    }

    @JvmStatic
    fun recordAll(files: Iterable<Path>): List<ArtifactRecord> {
        val records = files.map(::record).sortedBy(ArtifactRecord::name)
        require(records.map(ArtifactRecord::name).distinct().size == records.size) {
            "Artifact names must be unique"
        }
        return records
    }
}

package org.xdawn.as4.security;

import java.util.List;
import java.util.regex.Pattern;

public record SecurityPolicy(
        String id,
        PolicyLevel level,
        String description,
        boolean requireSignedArtifacts,
        boolean allowExternalNetwork,
        boolean allowNativeExtensions,
        boolean requireSafeXml,
        long maxArtifactBytes
) {
    private static final Pattern POLICY_ID = Pattern.compile("[A-Za-z][A-Za-z0-9._-]{0,79}");
    private static final long MIB = 1024L * 1024L;

    public SecurityPolicy {
        if (id == null || !POLICY_ID.matcher(id).matches()) {
            throw new IllegalArgumentException("Policy ID must contain 1-80 safe identifier characters");
        }
        if (level == null) {
            throw new IllegalArgumentException("Security level is required");
        }
        if (description == null || description.isBlank() || description.length() > 256) {
            throw new IllegalArgumentException("Policy description must contain 1-256 characters");
        }
        if (maxArtifactBytes < 1 || maxArtifactBytes > 1024L * MIB) {
            throw new IllegalArgumentException("Maximum artifact size must be between 1 byte and 1 GiB");
        }
        if (allowNativeExtensions || !requireSafeXml) {
            throw new IllegalArgumentException("Native extensions must be disabled and safe XML is mandatory");
        }
        if (level != PolicyLevel.BASIC &&
                (!requireSignedArtifacts || allowExternalNetwork || maxArtifactBytes > 64 * MIB)) {
            throw new IllegalArgumentException("Elevated policies must require signatures, deny external network, and cap artifacts at 64 MiB");
        }
        if (level == PolicyLevel.STRICT && maxArtifactBytes > 16 * MIB) {
            throw new IllegalArgumentException("Strict policies must cap artifacts at 16 MiB");
        }
    }

    public static SecurityPolicy defaults(String id, PolicyLevel level, String description) {
        return switch (level) {
            case BASIC -> new SecurityPolicy(id, level, description,
                    false, true, false, true, 256 * MIB);
            case ELEVATED -> new SecurityPolicy(id, level, description,
                    true, false, false, true, 64 * MIB);
            case STRICT -> new SecurityPolicy(id, level, description,
                    true, false, false, true, 16 * MIB);
        };
    }

    public static EffectivePolicy combine(List<SecurityPolicy> layers) {
        if (layers == null || layers.isEmpty()) {
            throw new IllegalArgumentException("At least one security policy layer is required");
        }
        var ids = layers.stream().map(SecurityPolicy::id).toList();
        if (ids.stream().distinct().count() != ids.size()) {
            throw new IllegalArgumentException("Security policy IDs must be unique within a bundle");
        }
        var level = layers.stream().map(SecurityPolicy::level)
                .max(Enum::compareTo).orElseThrow();
        return new EffectivePolicy(
                level,
                layers.stream().anyMatch(SecurityPolicy::requireSignedArtifacts),
                layers.stream().allMatch(SecurityPolicy::allowExternalNetwork),
                layers.stream().allMatch(SecurityPolicy::allowNativeExtensions),
                layers.stream().anyMatch(SecurityPolicy::requireSafeXml),
                layers.stream().mapToLong(SecurityPolicy::maxArtifactBytes).min().orElseThrow(),
                ids);
    }

    public record EffectivePolicy(
            PolicyLevel level,
            boolean requireSignedArtifacts,
            boolean allowExternalNetwork,
            boolean allowNativeExtensions,
            boolean requireSafeXml,
            long maxArtifactBytes,
            List<String> policyIds
    ) {
        public EffectivePolicy {
            policyIds = List.copyOf(policyIds);
        }
    }
}

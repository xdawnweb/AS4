package org.xdawn.as4.security;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermission;
import java.nio.file.attribute.PosixFilePermissions;
import java.security.KeyFactory;
import java.security.KeyPairGenerator;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.Signature;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.ArrayList;
import java.util.Base64;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

public final class SignedPolicyBundle {
    private static final byte[] MAGIC = "XSPB".getBytes(StandardCharsets.US_ASCII);
    private static final int VERSION = 1;
    private static final int SIGNATURE_BYTES = 64;
    private static final int MAX_PAYLOAD_BYTES = 1024 * 1024;

    private SignedPolicyBundle() {
    }

    public static void generateKeyPair(Path privateKeyPath, Path publicKeyPath) throws IOException {
        Path privatePath = privateKeyPath.toAbsolutePath().normalize();
        Path publicPath = publicKeyPath.toAbsolutePath().normalize();
        if (privatePath.equals(publicPath)) {
            throw new IllegalArgumentException("Private and public key paths must be different");
        }
        ensureNewPath(privatePath);
        ensureNewPath(publicPath);

        final java.security.KeyPair keyPair;
        try {
            keyPair = KeyPairGenerator.getInstance("Ed25519").generateKeyPair();
        } catch (java.security.GeneralSecurityException exception) {
            throw new IllegalStateException("Ed25519 is not available in this Java runtime", exception);
        }

        boolean privateCreated = false;
        try {
            writePemNew(privatePath, "PRIVATE KEY", keyPair.getPrivate().getEncoded(), true);
            privateCreated = true;
            writePemNew(publicPath, "PUBLIC KEY", keyPair.getPublic().getEncoded(), false);
        } catch (IOException | RuntimeException exception) {
            if (privateCreated) {
                Files.deleteIfExists(privatePath);
            }
            throw exception;
        }
    }

    public static void compile(List<Path> sourcePaths, Path output, Path privateKeyPath, Path publicKeyPath)
            throws IOException {
        List<SecurityPolicy> policies = readSources(sourcePaths);
        byte[] payload = encodePolicies(policies);
        writeSigned(payload, output, privateKeyPath, publicKeyPath);
    }

    public static void addLayer(
            Path existingBundle,
            Path addedSource,
            Path output,
            Path privateKeyPath,
            Path publicKeyPath
    ) throws IOException {
        List<SecurityPolicy> policies = new ArrayList<>(
                verify(existingBundle, publicKeyPath).policies());
        policies.add(SecurityPolicyCodec.read(addedSource));
        SecurityPolicy.combine(policies);
        writeSigned(encodePolicies(policies), output, privateKeyPath, publicKeyPath);
    }

    public static VerifiedPolicy verify(Path bundlePath, Path publicKeyPath) throws IOException {
        Path bundle = requireRegularFile(bundlePath, "XSPB policy bundle");
        long bundleSize = Files.size(bundle);
        if (bundleSize > MAGIC.length + 1L + Integer.BYTES + MAX_PAYLOAD_BYTES + SIGNATURE_BYTES) {
            throw new IllegalArgumentException("XSPB policy bundle exceeds the 1 MiB payload limit");
        }
        byte[] data = Files.readAllBytes(bundle);
        if (data.length < MAGIC.length + 1 + Integer.BYTES + SIGNATURE_BYTES) {
            throw new IllegalArgumentException("XSPB policy bundle is truncated");
        }
        for (int index = 0; index < MAGIC.length; index++) {
            if (data[index] != MAGIC[index]) {
                throw new IllegalArgumentException("XSPB policy bundle has an invalid signature");
            }
        }
        if (Byte.toUnsignedInt(data[MAGIC.length]) != VERSION) {
            throw new IllegalArgumentException("Unsupported XSPB version");
        }
        int payloadLength = readInt(data, MAGIC.length + 1);
        int headerLength = MAGIC.length + 1 + Integer.BYTES;
        if (payloadLength < 1 || payloadLength > MAX_PAYLOAD_BYTES
                || data.length != headerLength + payloadLength + SIGNATURE_BYTES) {
            throw new IllegalArgumentException("XSPB policy bundle has an invalid payload length");
        }
        byte[] payload = java.util.Arrays.copyOfRange(data, headerLength, headerLength + payloadLength);
        byte[] signatureBytes = java.util.Arrays.copyOfRange(data, headerLength + payloadLength, data.length);

        try {
            var signature = Signature.getInstance("Ed25519");
            signature.initVerify(readPublicKey(publicKeyPath));
            signature.update(data, 0, headerLength + payloadLength);
            if (!signature.verify(signatureBytes)) {
                throw new IllegalArgumentException("XSPB signature does not match the trusted public key");
            }
        } catch (java.security.GeneralSecurityException exception) {
            throw new IllegalArgumentException("Could not verify the XSPB signature", exception);
        }

        List<SecurityPolicy> policies = decodePolicies(payload);
        return new VerifiedPolicy(policies, SecurityPolicy.combine(policies));
    }

    private static List<SecurityPolicy> readSources(List<Path> sourcePaths) throws IOException {
        if (sourcePaths == null || sourcePaths.isEmpty()) {
            throw new IllegalArgumentException("At least one .xsp or .xspx policy source is required");
        }
        List<SecurityPolicy> policies = new ArrayList<>();
        for (Path source : sourcePaths) {
            policies.add(SecurityPolicyCodec.read(source));
        }
        SecurityPolicy.combine(policies);
        return List.copyOf(policies);
    }

    private static byte[] encodePolicies(List<SecurityPolicy> policies) {
        var root = new JsonObject();
        root.addProperty("format", "Xdawn Security Policy Binary");
        root.addProperty("version", VERSION);
        var items = new JsonArray();
        policies.forEach(policy -> items.add(SecurityPolicyCodec.policyJson(policy)));
        root.add("policies", items);
        byte[] payload = new com.google.gson.Gson().toJson(root).getBytes(StandardCharsets.UTF_8);
        if (payload.length > MAX_PAYLOAD_BYTES) {
            throw new IllegalArgumentException("Compiled policy bundle exceeds 1 MiB");
        }
        return payload;
    }

    private static List<SecurityPolicy> decodePolicies(byte[] payload) {
        try {
            var root = JsonParser.parseString(new String(payload, StandardCharsets.UTF_8)).getAsJsonObject();
            if (!root.has("format") || !"Xdawn Security Policy Binary".equals(root.get("format").getAsString())
                    || !root.has("version") || root.get("version").getAsInt() != VERSION
                    || !root.has("policies") || !root.get("policies").isJsonArray()) {
                throw new IllegalArgumentException("Unsupported XSPB payload");
            }
            if (root.size() != 3 || root.keySet().stream()
                    .anyMatch(field -> !Set.of("format", "version", "policies").contains(field))) {
                throw new IllegalArgumentException("XSPB payload contains unexpected fields");
            }
            List<SecurityPolicy> policies = new ArrayList<>();
            for (var item : root.getAsJsonArray("policies")) {
                if (!item.isJsonObject()) {
                    throw new IllegalArgumentException("XSPB policy entry must be an object");
                }
                policies.add(SecurityPolicyCodec.readJsonObject(item.getAsJsonObject()));
            }
            SecurityPolicy.combine(policies);
            return List.copyOf(policies);
        } catch (RuntimeException exception) {
            if (exception instanceof IllegalArgumentException) {
                throw exception;
            }
            throw new IllegalArgumentException("XSPB payload is invalid", exception);
        }
    }

    private static void writeSigned(byte[] payload, Path output, Path privateKeyPath, Path publicKeyPath)
            throws IOException {
        Path target = output.toAbsolutePath().normalize();
        if (!target.getFileName().toString().toLowerCase(java.util.Locale.ROOT).endsWith(".xspb")) {
            throw new IllegalArgumentException("Compiled policy output must use the .xspb extension");
        }
        ensureNewPath(target);
        PublicKey publicKey = readPublicKey(publicKeyPath);
        PrivateKey privateKey = readPrivateKey(privateKeyPath);
        byte[] header = header(payload.length);
        byte[] signed;
        try {
            var signer = Signature.getInstance("Ed25519");
            signer.initSign(privateKey);
            signer.update(header);
            signer.update(payload);
            signed = signer.sign();
            var verifier = Signature.getInstance("Ed25519");
            verifier.initVerify(publicKey);
            verifier.update(header);
            verifier.update(payload);
            if (!verifier.verify(signed)) {
                throw new IllegalArgumentException("Private and public signing keys do not match");
            }
        } catch (java.security.GeneralSecurityException exception) {
            throw new IllegalArgumentException("Could not sign the XSPB policy bundle", exception);
        }

        Path parent = target.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        Path temporary = Files.createTempFile(parent, ".xspb-", ".tmp");
        try {
            try (var outputStream = new DataOutputStream(Files.newOutputStream(temporary))) {
                outputStream.write(header);
                outputStream.write(payload);
                outputStream.write(signed);
            }
            Files.move(temporary, target);
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    private static byte[] header(int payloadLength) throws IOException {
        var bytes = new ByteArrayOutputStream();
        try (var output = new DataOutputStream(bytes)) {
            output.write(MAGIC);
            output.writeByte(VERSION);
            output.writeInt(payloadLength);
        }
        return bytes.toByteArray();
    }

    private static int readInt(byte[] data, int offset) {
        return (Byte.toUnsignedInt(data[offset]) << 24)
                | (Byte.toUnsignedInt(data[offset + 1]) << 16)
                | (Byte.toUnsignedInt(data[offset + 2]) << 8)
                | Byte.toUnsignedInt(data[offset + 3]);
    }

    private static PublicKey readPublicKey(Path path) throws IOException {
        byte[] encoded = readPem(path, "PUBLIC KEY");
        try {
            return KeyFactory.getInstance("Ed25519").generatePublic(new X509EncodedKeySpec(encoded));
        } catch (java.security.GeneralSecurityException exception) {
            throw new IllegalArgumentException("Trusted public key is not a valid Ed25519 key", exception);
        }
    }

    private static PrivateKey readPrivateKey(Path path) throws IOException {
        byte[] encoded = readPem(path, "PRIVATE KEY");
        try {
            return KeyFactory.getInstance("Ed25519").generatePrivate(new PKCS8EncodedKeySpec(encoded));
        } catch (java.security.GeneralSecurityException exception) {
            throw new IllegalArgumentException("Signing key is not a valid Ed25519 private key", exception);
        }
    }

    private static byte[] readPem(Path path, String label) throws IOException {
        Path key = requireRegularFile(path, "Key");
        if (Files.size(key) > 16 * 1024) {
            throw new IllegalArgumentException("Key file exceeds the 16 KiB limit");
        }
        String content = Files.readString(key, StandardCharsets.US_ASCII).strip();
        String begin = "-----BEGIN " + label + "-----";
        String end = "-----END " + label + "-----";
        if (!content.startsWith(begin) || !content.endsWith(end)) {
            throw new IllegalArgumentException("Key file must contain a PEM " + label);
        }
        String base64 = content.substring(begin.length(), content.length() - end.length())
                .replaceAll("\\s", "");
        try {
            return Base64.getDecoder().decode(base64);
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("Key file contains invalid PEM data", exception);
        }
    }

    private static void writePemNew(Path path, String label, byte[] encoded, boolean privateKey) throws IOException {
        Path absolute = path.toAbsolutePath().normalize();
        if (absolute.getParent() != null) {
            Files.createDirectories(absolute.getParent());
        }
        var permissions = privateKey
                ? Set.of(PosixFilePermission.OWNER_READ, PosixFilePermission.OWNER_WRITE)
                : PosixFilePermissions.fromString("rw-r--r--");
        String body = Base64.getMimeEncoder(64, new byte[] {'\n'}).encodeToString(encoded);
        String pem = "-----BEGIN " + label + "-----\n" + body + "\n-----END " + label + "-----\n";
        writeNewKeyFile(absolute, pem.getBytes(StandardCharsets.US_ASCII), permissions);
    }

    private static void writeNewKeyFile(
            Path path,
            byte[] contents,
            Set<PosixFilePermission> permissions
    ) throws IOException {
        var options = Set.<java.nio.file.OpenOption>of(
                java.nio.file.StandardOpenOption.CREATE_NEW,
                java.nio.file.StandardOpenOption.WRITE);
        java.nio.channels.SeekableByteChannel channel;
        if (Files.getFileStore(path.getParent()).supportsFileAttributeView("posix")) {
            channel = Files.newByteChannel(path, options, PosixFilePermissions.asFileAttribute(permissions));
        } else {
            channel = Files.newByteChannel(path, options);
        }
        try (var openedChannel = channel) {
            writeFully(openedChannel, contents);
        } catch (IOException | RuntimeException exception) {
            try {
                Files.deleteIfExists(path);
            } catch (IOException cleanupException) {
                exception.addSuppressed(cleanupException);
            }
            throw exception;
        }
    }

    private static void writeFully(java.nio.channels.SeekableByteChannel channel, byte[] contents)
            throws IOException {
        var buffer = ByteBuffer.wrap(contents);
        while (buffer.hasRemaining()) {
            channel.write(buffer);
        }
    }

    private static void ensureNewPath(Path path) throws IOException {
        Path absolute = path.toAbsolutePath().normalize();
        if (Files.exists(absolute, LinkOption.NOFOLLOW_LINKS)) {
            throw new IllegalArgumentException("Refusing to overwrite existing file: " + absolute);
        }
        if (absolute.getParent() != null) {
            Files.createDirectories(absolute.getParent());
        }
    }

    private static Path requireRegularFile(Path path, String description) throws IOException {
        Path absolute = path.toAbsolutePath().normalize();
        if (!Files.isRegularFile(absolute, LinkOption.NOFOLLOW_LINKS)) {
            throw new IllegalArgumentException(description + " must be a regular, non-symlink file: " + path);
        }
        return absolute;
    }

    private static String extension(Path path) {
        String name = path.getFileName().toString().toLowerCase(java.util.Locale.ROOT);
        int dot = name.lastIndexOf('.');
        return dot < 0 ? "" : name.substring(dot);
    }

    public record VerifiedPolicy(List<SecurityPolicy> policies, SecurityPolicy.EffectivePolicy effective) {
        public VerifiedPolicy {
            policies = List.copyOf(policies);
        }
    }
}

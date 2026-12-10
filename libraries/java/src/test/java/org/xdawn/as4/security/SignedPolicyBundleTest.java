package org.xdawn.as4.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermission;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SignedPolicyBundleTest {
    @TempDir
    Path temporaryDirectory;

    @Test
    void createsAndReadsBothEditableSourceFormats() throws Exception {
        var basic = SecurityPolicy.defaults("base", PolicyLevel.BASIC, "Basic policy");
        var advanced = SecurityPolicy.defaults("advanced", PolicyLevel.ELEVATED, "Advanced <policy>");
        Path xsp = temporaryDirectory.resolve("base.xsp");
        Path xspx = temporaryDirectory.resolve("advanced.xspx");

        SecurityPolicyCodec.create(basic, xsp);
        SecurityPolicyCodec.create(advanced, xspx);

        assertEquals(basic, SecurityPolicyCodec.read(xsp));
        assertEquals(advanced, SecurityPolicyCodec.read(xspx));
        assertThrows(IllegalArgumentException.class, () -> SecurityPolicyCodec.create(basic, xsp));
    }

    @Test
    void signsLayeredBinaryPoliciesAndRejectsTamperingOrUntrustedKeys() throws Exception {
        Path firstPolicy = temporaryDirectory.resolve("basic.xsp");
        Path secondPolicy = temporaryDirectory.resolve("strict.xspx");
        SecurityPolicyCodec.create(
                SecurityPolicy.defaults("basic", PolicyLevel.BASIC, "Basic protections"), firstPolicy);
        SecurityPolicyCodec.create(
                SecurityPolicy.defaults("strict", PolicyLevel.STRICT, "Strict protections"), secondPolicy);

        Path privateKey = temporaryDirectory.resolve("policy-private.pem");
        Path publicKey = temporaryDirectory.resolve("policy-public.pem");
        Path otherPrivateKey = temporaryDirectory.resolve("other-private.pem");
        Path otherPublicKey = temporaryDirectory.resolve("other-public.pem");
        SignedPolicyBundle.generateKeyPair(privateKey, publicKey);
        SignedPolicyBundle.generateKeyPair(otherPrivateKey, otherPublicKey);
        if (Files.getFileStore(privateKey).supportsFileAttributeView("posix")) {
            assertEquals(Set.of(PosixFilePermission.OWNER_READ, PosixFilePermission.OWNER_WRITE),
                    Files.getPosixFilePermissions(privateKey));
        }

        Path bundle = temporaryDirectory.resolve("security.xspb");
        SignedPolicyBundle.compile(List.of(firstPolicy, secondPolicy), bundle, privateKey, publicKey);
        var verified = SignedPolicyBundle.verify(bundle, publicKey);

        assertEquals(List.of("basic", "strict"), verified.effective().policyIds());
        assertEquals(PolicyLevel.STRICT, verified.effective().level());
        assertTrue(verified.effective().requireSignedArtifacts());
        assertFalse(verified.effective().allowExternalNetwork());
        assertEquals(16L * 1024 * 1024, verified.effective().maxArtifactBytes());
        assertThrows(IllegalArgumentException.class,
                () -> SignedPolicyBundle.verify(bundle, otherPublicKey));

        byte[] tampered = Files.readAllBytes(bundle);
        tampered[tampered.length - 1] ^= 1;
        Path modifiedBundle = temporaryDirectory.resolve("modified.xspb");
        Files.write(modifiedBundle, tampered);
        assertThrows(IllegalArgumentException.class,
                () -> SignedPolicyBundle.verify(modifiedBundle, publicKey));
    }

    @Test
    void addsLayersOnlyToNewSignedBundlesAndRejectsDuplicateIds() throws Exception {
        Path privateKey = temporaryDirectory.resolve("policy-private.pem");
        Path publicKey = temporaryDirectory.resolve("policy-public.pem");
        SignedPolicyBundle.generateKeyPair(privateKey, publicKey);

        Path basic = temporaryDirectory.resolve("basic.xsp");
        Path elevated = temporaryDirectory.resolve("elevated.xsp");
        SecurityPolicyCodec.create(
                SecurityPolicy.defaults("shared", PolicyLevel.BASIC, "Basic"), basic);
        SecurityPolicyCodec.create(
                SecurityPolicy.defaults("shared", PolicyLevel.ELEVATED, "Elevated"), elevated);
        Path initialBundle = temporaryDirectory.resolve("initial.xspb");
        SignedPolicyBundle.compile(List.of(basic), initialBundle, privateKey, publicKey);
        Path output = temporaryDirectory.resolve("layered.xspb");
        Path additional = temporaryDirectory.resolve("additional.xspx");
        SecurityPolicyCodec.create(
                SecurityPolicy.defaults("additional", PolicyLevel.ELEVATED, "Additional"), additional);
        SignedPolicyBundle.addLayer(initialBundle, additional, output, privateKey, publicKey);
        assertEquals(2, SignedPolicyBundle.verify(output, publicKey).policies().size());
        assertEquals(1, SignedPolicyBundle.verify(initialBundle, publicKey).policies().size());

        assertThrows(IllegalArgumentException.class, () -> SignedPolicyBundle.addLayer(
                initialBundle, elevated, temporaryDirectory.resolve("duplicate.xspb"), privateKey, publicKey));
        assertTrue(Files.exists(output));
        assertThrows(IllegalArgumentException.class,
                () -> SignedPolicyBundle.compile(List.of(basic), initialBundle, privateKey, publicKey));
    }

    @Test
    void rejectsRulesThatWeakenTheirDeclaredSecurityLevel() {
        assertThrows(IllegalArgumentException.class, () -> new SecurityPolicy(
                "strict-but-open",
                PolicyLevel.STRICT,
                "Invalid strict policy",
                true,
                true,
                false,
                true,
                16L * 1024 * 1024));
        assertThrows(IllegalArgumentException.class, () -> new SecurityPolicy(
                "basic-with-native",
                PolicyLevel.BASIC,
                "Invalid native extension policy",
                false,
                true,
                true,
                true,
                256L * 1024 * 1024));
    }

    @Test
    void rejectsUnknownFieldsAndUnsafeXmlPolicySources() throws Exception {
        Path unknownField = temporaryDirectory.resolve("unknown.xsp");
        Files.writeString(unknownField, """
                {
                  "format":"Xdawn Security Policy",
                  "version":1,
                  "id":"test.unknown",
                  "level":"basic",
                  "description":"Unknown field test",
                  "rules":{
                    "requireSignedArtifacts":false,
                    "allowExternalNetwork":true,
                    "allowNativeExtensions":false,
                    "requireSafeXml":true,
                    "maxArtifactBytes":268435456
                  },
                  "unexpected":true
                }
                """);
        assertThrows(IllegalArgumentException.class, () -> SecurityPolicyCodec.read(unknownField));

        Path unsafeXml = temporaryDirectory.resolve("unsafe.xspx");
        Files.writeString(unsafeXml, """
                <!DOCTYPE xspx [<!ENTITY x SYSTEM "file:///etc/passwd">]>
                <xspx format="Advanced Xdawn Security Policy" version="1">
                  <policy id="test.unsafe" level="basic" description="&x;">
                    <rules requireSignedArtifacts="false" allowExternalNetwork="true"
                           allowNativeExtensions="false" requireSafeXml="true"
                           maxArtifactBytes="268435456"/>
                  </policy>
                </xspx>
                """);
        assertThrows(IllegalArgumentException.class, () -> SecurityPolicyCodec.read(unsafeXml));
    }
}

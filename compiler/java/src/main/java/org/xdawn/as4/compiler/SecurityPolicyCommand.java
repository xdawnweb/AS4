package org.xdawn.as4.compiler;

import com.google.gson.GsonBuilder;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Path;
import java.util.ArrayList;
import org.xdawn.as4.security.PolicyLevel;
import org.xdawn.as4.security.SecurityPolicy;
import org.xdawn.as4.security.SecurityPolicyCodec;
import org.xdawn.as4.security.SignedPolicyBundle;

final class SecurityPolicyCommand {
    int run(String[] args, PrintStream out, PrintStream err) {
        if (args.length < 2) {
            return usage(err);
        }
        try {
            return switch (args[1]) {
                case "keygen" -> generateKeys(args, out, err);
                case "create" -> createPolicy(args, out, err);
                case "compile" -> compilePolicies(args, out, err);
                case "add" -> addLayer(args, out, err);
                case "verify" -> verifyBundle(args, out, err);
                default -> usage(err);
            };
        } catch (IOException | IllegalArgumentException | IllegalStateException exception) {
            err.println("as4: security policy operation failed: " + exception.getMessage());
            return 1;
        }
    }

    private int generateKeys(String[] args, PrintStream out, PrintStream err) throws IOException {
        if (args.length != 4) {
            err.println("Usage: as4 policy keygen <private-key.pem> <public-key.pem>");
            return 2;
        }
        SignedPolicyBundle.generateKeyPair(Path.of(args[2]), Path.of(args[3]));
        out.println("Ed25519 policy signing keys created. Keep the private key secret.");
        return 0;
    }

    private int createPolicy(String[] args, PrintStream out, PrintStream err) throws IOException {
        if (args.length != 6) {
            err.println("Usage: as4 policy create <basic|elevated|strict> <policy-id> <description> <output.xsp|output.xspx>");
            return 2;
        }
        var level = PolicyLevel.parse(args[2]);
        var policy = SecurityPolicy.defaults(args[3], level, args[4]);
        SecurityPolicyCodec.create(policy, Path.of(args[5]));
        out.println("New " + level.formatName() + " policy source created: " + args[5]);
        return 0;
    }

    private int compilePolicies(String[] args, PrintStream out, PrintStream err) throws IOException {
        if (args.length < 6) {
            err.println("Usage: as4 policy compile <output.xspb> <private-key.pem> <public-key.pem> <policy.xsp|policy.xspx>...");
            return 2;
        }
        var sources = new ArrayList<Path>();
        for (int index = 5; index < args.length; index++) {
            sources.add(Path.of(args[index]));
        }
        SignedPolicyBundle.compile(sources, Path.of(args[2]), Path.of(args[3]), Path.of(args[4]));
        out.println("Signed XSPB policy bundle created: " + args[2]);
        return 0;
    }

    private int addLayer(String[] args, PrintStream out, PrintStream err) throws IOException {
        if (args.length != 7) {
            err.println("Usage: as4 policy add <existing.xspb> <new-policy.xsp|new-policy.xspx> <output.xspb> <private-key.pem> <public-key.pem>");
            return 2;
        }
        SignedPolicyBundle.addLayer(
                Path.of(args[2]), Path.of(args[3]), Path.of(args[4]), Path.of(args[5]), Path.of(args[6]));
        out.println("Signed policy layer added to a new bundle: " + args[4]);
        return 0;
    }

    private int verifyBundle(String[] args, PrintStream out, PrintStream err) throws IOException {
        if (args.length != 4) {
            err.println("Usage: as4 policy verify <policy.xspb> <trusted-public-key.pem>");
            return 2;
        }
        var verified = SignedPolicyBundle.verify(Path.of(args[2]), Path.of(args[3]));
        var report = new VerificationReport(
                verified.policies().stream().map(SecurityPolicy::id).toList(),
                verified.effective());
        out.println(new GsonBuilder().setPrettyPrinting().create().toJson(report));
        return 0;
    }

    private int usage(PrintStream err) {
        err.println("Usage: as4 policy <keygen|create|compile|add|verify> ...");
        return 2;
    }

    private record VerificationReport(
            java.util.List<String> policies,
            SecurityPolicy.EffectivePolicy effective
    ) {
    }
}

package org.xdawn.as4.security;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import org.xml.sax.SAXException;
import org.xml.sax.SAXParseException;
import org.w3c.dom.Element;

public final class SecurityPolicyCodec {
    private static final int MAX_SOURCE_BYTES = 1024 * 1024;
    private static final String XSP_FORMAT = "Xdawn Security Policy";
    private static final String XSPX_FORMAT = "Advanced Xdawn Security Policy";

    private SecurityPolicyCodec() {
    }

    public static SecurityPolicy read(Path source) throws IOException {
        Path path = requireRegularFile(source);
        if (Files.size(path) > MAX_SOURCE_BYTES) {
            throw new IllegalArgumentException("Security policy source exceeds 1 MiB");
        }
        return switch (extension(path)) {
            case ".xsp" -> readJson(path);
            case ".xspx" -> readXml(path);
            default -> throw new IllegalArgumentException("Policy source must use .xsp or .xspx");
        };
    }

    public static void create(SecurityPolicy policy, Path output) throws IOException {
        Path path = prepareNewPath(output);
        String content = switch (extension(path)) {
            case ".xsp" -> renderJson(policy);
            case ".xspx" -> renderXml(policy);
            default -> throw new IllegalArgumentException("Policy source must use .xsp or .xspx");
        };
        Files.writeString(path, content, StandardCharsets.UTF_8,
                java.nio.file.StandardOpenOption.CREATE_NEW,
                java.nio.file.StandardOpenOption.WRITE);
    }

    static JsonObject policyJson(SecurityPolicy policy) {
        var root = new JsonObject();
        root.addProperty("format", XSP_FORMAT);
        root.addProperty("version", 1);
        root.addProperty("id", policy.id());
        root.addProperty("level", policy.level().formatName());
        root.addProperty("description", policy.description());
        var rules = new JsonObject();
        rules.addProperty("requireSignedArtifacts", policy.requireSignedArtifacts());
        rules.addProperty("allowExternalNetwork", policy.allowExternalNetwork());
        rules.addProperty("allowNativeExtensions", policy.allowNativeExtensions());
        rules.addProperty("requireSafeXml", policy.requireSafeXml());
        rules.addProperty("maxArtifactBytes", policy.maxArtifactBytes());
        root.add("rules", rules);
        return root;
    }

    private static SecurityPolicy readJson(Path path) throws IOException {
        final JsonObject root;
        try {
            var parsed = JsonParser.parseString(Files.readString(path, StandardCharsets.UTF_8));
            if (!parsed.isJsonObject()) {
                throw new IllegalArgumentException("XSP document must be a JSON object");
            }
            root = parsed.getAsJsonObject();
        } catch (RuntimeException exception) {
            if (exception instanceof IllegalArgumentException) {
                throw exception;
            }
            throw new IllegalArgumentException("XSP document is not valid JSON", exception);
        }
        if (!root.has("format") || !XSP_FORMAT.equals(root.get("format").getAsString())
                || !root.has("version") || root.get("version").getAsInt() != 1) {
            throw new IllegalArgumentException("Unsupported XSP format or version");
        }
        rejectUnknownFields(root, java.util.Set.of("format", "version", "id", "level", "description", "rules"));
        return readJsonObject(root);
    }

    static SecurityPolicy readJsonObject(JsonObject root) {
        if (!root.has("format") || !XSP_FORMAT.equals(root.get("format").getAsString())
                || !root.has("version") || root.get("version").getAsInt() != 1) {
            throw new IllegalArgumentException("Unsupported XSP policy entry");
        }
        rejectUnknownFields(root, java.util.Set.of("format", "version", "id", "level", "description", "rules"));
        var rules = requiredObject(root, "rules");
        rejectUnknownFields(rules, java.util.Set.of(
                "requireSignedArtifacts", "allowExternalNetwork", "allowNativeExtensions",
                "requireSafeXml", "maxArtifactBytes"));
        return new SecurityPolicy(
                requiredString(root, "id"),
                PolicyLevel.parse(requiredString(root, "level")),
                requiredString(root, "description"),
                requiredBoolean(rules, "requireSignedArtifacts"),
                requiredBoolean(rules, "allowExternalNetwork"),
                requiredBoolean(rules, "allowNativeExtensions"),
                requiredBoolean(rules, "requireSafeXml"),
                requiredLong(rules, "maxArtifactBytes"));
    }

    private static SecurityPolicy readXml(Path path) throws IOException {
        try {
            var factory = DocumentBuilderFactory.newInstance();
            factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
            factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
            factory.setXIncludeAware(false);
            factory.setExpandEntityReferences(false);
            factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
            factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
            var builder = factory.newDocumentBuilder();
            builder.setErrorHandler(new org.xml.sax.helpers.DefaultHandler() {
                @Override
                public void error(SAXParseException exception) throws SAXException {
                    throw exception;
                }

                @Override
                public void fatalError(SAXParseException exception) throws SAXException {
                    throw exception;
                }
            });
            var root = builder.parse(path.toFile()).getDocumentElement();
            if (!"xspx".equals(root.getTagName())
                    || !"Advanced Xdawn Security Policy".equals(root.getAttribute("format"))
                    || !"1".equals(root.getAttribute("version"))) {
                throw new IllegalArgumentException("Unsupported XSPX format or version");
            }
            requireAttributes(root, java.util.Set.of("format", "version"));
            Element policy = onlyChildElement(root, "policy");
            Element rules = onlyChildElement(policy, "rules");
            requireAttributes(policy, java.util.Set.of("id", "level", "description"));
            requireAttributes(rules, java.util.Set.of(
                    "requireSignedArtifacts", "allowExternalNetwork", "allowNativeExtensions",
                    "requireSafeXml", "maxArtifactBytes"));
            return new SecurityPolicy(
                    requiredAttribute(policy, "id"),
                    PolicyLevel.parse(requiredAttribute(policy, "level")),
                    requiredAttribute(policy, "description"),
                    requiredBooleanAttribute(rules, "requireSignedArtifacts"),
                    requiredBooleanAttribute(rules, "allowExternalNetwork"),
                    requiredBooleanAttribute(rules, "allowNativeExtensions"),
                    requiredBooleanAttribute(rules, "requireSafeXml"),
                    Long.parseLong(requiredAttribute(rules, "maxArtifactBytes")));
        } catch (IllegalArgumentException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new IllegalArgumentException("XSPX document is not valid safe XML: " + exception.getMessage(),
                    exception);
        }
    }

    private static String renderJson(SecurityPolicy policy) {
        return new com.google.gson.GsonBuilder().setPrettyPrinting().create()
                .toJson(policyJson(policy)) + "\n";
    }

    private static String renderXml(SecurityPolicy policy) {
        var description = escapeXml(policy.description());
        return """
                <?xml version="1.0" encoding="UTF-8"?>
                <xspx format="Advanced Xdawn Security Policy" version="1">
                  <policy id="%s" level="%s" description="%s">
                    <rules requireSignedArtifacts="%s" allowExternalNetwork="%s"
                           allowNativeExtensions="%s" requireSafeXml="%s" maxArtifactBytes="%d"/>
                  </policy>
                </xspx>
                """.formatted(
                policy.id(), policy.level().formatName(), description,
                policy.requireSignedArtifacts(), policy.allowExternalNetwork(),
                policy.allowNativeExtensions(), policy.requireSafeXml(), policy.maxArtifactBytes());
    }

    private static Element onlyChildElement(Element parent, String expectedName) {
        Element match = null;
        var children = parent.getChildNodes();
        for (int index = 0; index < children.getLength(); index++) {
            var child = children.item(index);
            if (child instanceof Element element) {
                if (match != null || !expectedName.equals(element.getTagName())) {
                    throw new IllegalArgumentException("Unexpected or duplicate XSPX element");
                }
                match = element;
            } else if (child.getNodeType() == org.w3c.dom.Node.TEXT_NODE
                    && !child.getTextContent().isBlank()) {
                throw new IllegalArgumentException("Unexpected text in XSPX document");
            }
        }
        if (match == null) {
            throw new IllegalArgumentException("Missing XSPX element: " + expectedName);
        }
        return match;
    }

    private static String requiredAttribute(Element element, String name) {
        if (!element.hasAttribute(name)) {
            throw new IllegalArgumentException("Missing XSPX attribute: " + name);
        }
        return element.getAttribute(name);
    }

    private static void requireAttributes(Element element, java.util.Set<String> allowed) {
        var attributes = element.getAttributes();
        for (int index = 0; index < attributes.getLength(); index++) {
            if (!allowed.contains(attributes.item(index).getNodeName())) {
                throw new IllegalArgumentException(
                        "Unexpected XSPX attribute: " + attributes.item(index).getNodeName());
            }
        }
        if (attributes.getLength() != allowed.size()) {
            throw new IllegalArgumentException(
                    "Missing required XSPX attributes on <" + element.getTagName() + ">");
        }
    }

    private static void rejectUnknownFields(JsonObject object, java.util.Set<String> allowed) {
        for (var field : object.keySet()) {
            if (!allowed.contains(field)) {
                throw new IllegalArgumentException("Unexpected XSP field: " + field);
            }
        }
        if (object.size() != allowed.size()) {
            throw new IllegalArgumentException("XSP document is missing required fields");
        }
    }

    private static boolean requiredBooleanAttribute(Element element, String name) {
        return parseBoolean(requiredAttribute(element, name), name);
    }

    private static JsonObject requiredObject(JsonObject object, String name) {
        if (!object.has(name) || !object.get(name).isJsonObject()) {
            throw new IllegalArgumentException("XSP field must be an object: " + name);
        }
        return object.getAsJsonObject(name);
    }

    private static String requiredString(JsonObject object, String name) {
        if (!object.has(name) || !object.get(name).isJsonPrimitive()
                || !object.getAsJsonPrimitive(name).isString()) {
            throw new IllegalArgumentException("XSP field must be a string: " + name);
        }
        return object.get(name).getAsString();
    }

    private static boolean requiredBoolean(JsonObject object, String name) {
        if (!object.has(name) || !object.get(name).isJsonPrimitive()
                || !object.getAsJsonPrimitive(name).isBoolean()) {
            throw new IllegalArgumentException("XSP rule must be boolean: " + name);
        }
        return object.get(name).getAsBoolean();
    }

    private static long requiredLong(JsonObject object, String name) {
        if (!object.has(name) || !object.get(name).isJsonPrimitive()
                || !object.getAsJsonPrimitive(name).isNumber()) {
            throw new IllegalArgumentException("XSP rule must be a number: " + name);
        }
        try {
            return object.get(name).getAsBigDecimal().longValueExact();
        } catch (ArithmeticException exception) {
            throw new IllegalArgumentException("XSP rule must be an integer: " + name, exception);
        }
    }

    private static boolean parseBoolean(String value, String name) {
        if ("true".equals(value)) {
            return true;
        }
        if ("false".equals(value)) {
            return false;
        }
        throw new IllegalArgumentException("XSPX rule must be true or false: " + name);
    }

    private static String escapeXml(String value) {
        return value.replace("&", "&amp;").replace("<", "&lt;")
                .replace(">", "&gt;").replace("\"", "&quot;").replace("'", "&apos;");
    }

    private static Path requireRegularFile(Path path) throws IOException {
        Path absolute = path.toAbsolutePath().normalize();
        if (!Files.isRegularFile(absolute, LinkOption.NOFOLLOW_LINKS)) {
            throw new IllegalArgumentException("Policy source must be a regular, non-symlink file: " + path);
        }
        return absolute;
    }

    private static Path prepareNewPath(Path output) throws IOException {
        Path path = output.toAbsolutePath().normalize();
        if (path.getParent() != null) {
            Files.createDirectories(path.getParent());
        }
        if (Files.exists(path, LinkOption.NOFOLLOW_LINKS)) {
            throw new IllegalArgumentException("Refusing to overwrite an existing policy: " + path);
        }
        return path;
    }

    private static String extension(Path path) {
        String name = path.getFileName().toString().toLowerCase(java.util.Locale.ROOT);
        int dot = name.lastIndexOf('.');
        return dot < 0 ? "" : name.substring(dot);
    }
}

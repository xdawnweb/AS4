package org.xdawn.as4.compiler;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class AsSourceConverter {
    private static final Pattern VARIABLE = Pattern.compile(
            "^(\\s*)(var|const)\\s+([A-Za-z_$][A-Za-z0-9_$]*)"
                    + "(?:\\s*:\\s*(?:\\*|[A-Za-z_$][A-Za-z0-9_$]*))?\\s*=\\s*(.+);\\s*$");
    private static final Pattern TRACE = Pattern.compile("^(\\s*)trace\\((.*)\\);\\s*$");

    private AsSourceConverter() {
    }

    static String convert(String source) {
        StringBuilder converted = new StringBuilder();
        String[] lines = source.split("\\R", -1);
        for (int index = 0; index < lines.length; index++) {
            String line = lines[index];
            Matcher variable = VARIABLE.matcher(line);
            Matcher trace = TRACE.matcher(line);
            if (line.isBlank() || line.stripLeading().startsWith("//")) {
                converted.append(line);
            } else if (variable.matches()) {
                String keyword = variable.group(2).equals("var") ? "let" : "const";
                converted.append(variable.group(1)).append(keyword).append(' ')
                        .append(variable.group(3)).append(" = ")
                        .append(variable.group(4)).append(';');
            } else if (trace.matches()) {
                converted.append(trace.group(1)).append("print(").append(trace.group(2)).append(");");
            } else {
                throw new IllegalArgumentException(
                        "Unsupported ActionScript syntax on line " + (index + 1)
                                + "; supported forms are typed/untyped var or const declarations and trace(...)");
            }
            if (index < lines.length - 1) {
                converted.append('\n');
            }
        }
        return converted.toString();
    }
}

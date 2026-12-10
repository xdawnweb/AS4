package org.xdawn.as4.compiler;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

record SemanticModel(Map<String, SemanticType> symbolTypes) {
    SemanticModel {
        symbolTypes = Collections.unmodifiableMap(new LinkedHashMap<>(symbolTypes));
    }
}

package com.accfcx.dsl.feature.ast;

import java.util.Map;

/**
 * Map字面量表达式
 * Map literal expression: {key1: value1, key2: value2, ...}
 */
public class MapExpr extends AstNode {
    private final Map<AstNode, AstNode> entries;

    public MapExpr(Map<AstNode, AstNode> entries) {
        this.entries = entries;
    }

    public Map<AstNode, AstNode> getEntries() {
        return entries;
    }

    @Override
    public <T> T accept(AstVisitor<T> visitor) {
        return visitor.visitMap(this);
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder("{");
        boolean first = true;
        for (Map.Entry<AstNode, AstNode> entry : entries.entrySet()) {
            if (!first) sb.append(", ");
            sb.append(entry.getKey()).append(": ").append(entry.getValue());
            first = false;
        }
        sb.append("}");
        return sb.toString();
    }
}

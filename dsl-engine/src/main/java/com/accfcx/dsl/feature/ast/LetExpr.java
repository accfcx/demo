package com.accfcx.dsl.feature.ast;

import java.util.Map;

/**
 * Let表达式
 * Let expression: let x = 1, y = 2 in x + y
 */
public class LetExpr extends AstNode {
    private final Map<String, AstNode> bindings;
    private final AstNode body;

    public LetExpr(Map<String, AstNode> bindings, AstNode body) {
        this.bindings = bindings;
        this.body = body;
    }

    public Map<String, AstNode> getBindings() {
        return bindings;
    }

    public AstNode getBody() {
        return body;
    }

    @Override
    public <T> T accept(AstVisitor<T> visitor) {
        return visitor.visitLet(this);
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder("let ");
        boolean first = true;
        for (Map.Entry<String, AstNode> entry : bindings.entrySet()) {
            if (!first) sb.append(", ");
            sb.append(entry.getKey()).append(" = ").append(entry.getValue());
            first = false;
        }
        sb.append(" in ").append(body);
        return sb.toString();
    }
}

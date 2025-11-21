package com.accfcx.dsl.feature.ast;

/**
 * 字面量表达式
 * Literal expression: numbers, strings, booleans, null
 */
public class LiteralExpr extends AstNode {
    private final Object value;

    public LiteralExpr(Object value) {
        this.value = value;
    }

    public Object getValue() {
        return value;
    }

    @Override
    public <T> T accept(AstVisitor<T> visitor) {
        return visitor.visitLiteral(this);
    }

    @Override
    public String toString() {
        if (value == null) return "null";
        if (value instanceof String) return "\"" + value + "\"";
        return value.toString();
    }
}

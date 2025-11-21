package com.accfcx.dsl.sql.parser.ast;

/**
 * 字面量表达式
 */
public class LiteralExpr extends SqlNode {
    private final Object value;

    public LiteralExpr(Object value) {
        this.value = value;
    }

    public Object getValue() {
        return value;
    }

    @Override
    public <T> T accept(SqlVisitor<T> visitor) {
        return visitor.visitLiteral(this);
    }

    @Override
    public String toString() {
        if (value == null) return "NULL";
        if (value instanceof String) return "'" + value + "'";
        return value.toString();
    }
}

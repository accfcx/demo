package com.accfcx.dsl.sql.parser.ast;

/**
 * IS NULL表达式
 */
public class IsNullExpr extends SqlNode {
    private final SqlNode expression;
    private final boolean not;

    public IsNullExpr(SqlNode expression, boolean not) {
        this.expression = expression;
        this.not = not;
    }

    public SqlNode getExpression() {
        return expression;
    }

    public boolean isNot() {
        return not;
    }

    @Override
    public <T> T accept(SqlVisitor<T> visitor) {
        return visitor.visitIsNull(this);
    }
}

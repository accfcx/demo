package com.accfcx.dsl.sql.parser.ast;

/**
 * BETWEEN表达式
 */
public class BetweenExpr extends SqlNode {
    private final SqlNode expression;
    private final SqlNode low;
    private final SqlNode high;
    private final boolean not;

    public BetweenExpr(SqlNode expression, SqlNode low, SqlNode high, boolean not) {
        this.expression = expression;
        this.low = low;
        this.high = high;
        this.not = not;
    }

    public SqlNode getExpression() {
        return expression;
    }

    public SqlNode getLow() {
        return low;
    }

    public SqlNode getHigh() {
        return high;
    }

    public boolean isNot() {
        return not;
    }

    @Override
    public <T> T accept(SqlVisitor<T> visitor) {
        return visitor.visitBetween(this);
    }
}

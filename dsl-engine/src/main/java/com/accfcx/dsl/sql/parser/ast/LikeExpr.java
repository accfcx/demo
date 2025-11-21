package com.accfcx.dsl.sql.parser.ast;

/**
 * LIKE表达式
 */
public class LikeExpr extends SqlNode {
    private final SqlNode expression;
    private final SqlNode pattern;
    private final boolean not;

    public LikeExpr(SqlNode expression, SqlNode pattern, boolean not) {
        this.expression = expression;
        this.pattern = pattern;
        this.not = not;
    }

    public SqlNode getExpression() {
        return expression;
    }

    public SqlNode getPattern() {
        return pattern;
    }

    public boolean isNot() {
        return not;
    }

    @Override
    public <T> T accept(SqlVisitor<T> visitor) {
        return visitor.visitLike(this);
    }
}

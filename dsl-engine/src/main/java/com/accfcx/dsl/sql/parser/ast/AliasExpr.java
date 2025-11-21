package com.accfcx.dsl.sql.parser.ast;

/**
 * 别名表达式
 */
public class AliasExpr extends SqlNode {
    private final SqlNode expression;
    private final String alias;

    public AliasExpr(SqlNode expression, String alias) {
        this.expression = expression;
        this.alias = alias;
    }

    public SqlNode getExpression() {
        return expression;
    }

    public String getAlias() {
        return alias;
    }

    @Override
    public <T> T accept(SqlVisitor<T> visitor) {
        return visitor.visitAlias(this);
    }

    @Override
    public String toString() {
        return expression + " AS " + alias;
    }
}

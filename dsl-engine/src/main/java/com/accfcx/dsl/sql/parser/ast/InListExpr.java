package com.accfcx.dsl.sql.parser.ast;

import java.util.List;

/**
 * IN列表表达式
 */
public class InListExpr extends SqlNode {
    private final SqlNode expression;
    private final List<SqlNode> values;
    private final boolean not;

    public InListExpr(SqlNode expression, List<SqlNode> values, boolean not) {
        this.expression = expression;
        this.values = values;
        this.not = not;
    }

    public SqlNode getExpression() {
        return expression;
    }

    public List<SqlNode> getValues() {
        return values;
    }

    public boolean isNot() {
        return not;
    }

    @Override
    public <T> T accept(SqlVisitor<T> visitor) {
        return visitor.visitInList(this);
    }
}

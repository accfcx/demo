package com.accfcx.dsl.sql.parser.ast;

/**
 * 子查询表达式
 */
public class SubqueryExpr extends SqlNode {
    private final SelectStmt subquery;

    public SubqueryExpr(SelectStmt subquery) {
        this.subquery = subquery;
    }

    public SelectStmt getSubquery() {
        return subquery;
    }

    @Override
    public <T> T accept(SqlVisitor<T> visitor) {
        return visitor.visitSubquery(this);
    }
}

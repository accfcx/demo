package com.accfcx.dsl.sql.parser.ast;

/**
 * 子查询表引用
 */
public class SubqueryRef extends TableRef {
    private final SelectStmt subquery;
    private final String alias;

    public SubqueryRef(SelectStmt subquery, String alias) {
        this.subquery = subquery;
        this.alias = alias;
    }

    public SelectStmt getSubquery() {
        return subquery;
    }

    @Override
    public String getAlias() {
        return alias;
    }
}

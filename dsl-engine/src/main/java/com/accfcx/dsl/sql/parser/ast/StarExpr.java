package com.accfcx.dsl.sql.parser.ast;

/**
 * 星号表达式 (SELECT *)
 */
public class StarExpr extends SqlNode {
    private final String table; // 可选的表名: table.*

    public StarExpr() {
        this(null);
    }

    public StarExpr(String table) {
        this.table = table;
    }

    public String getTable() {
        return table;
    }

    @Override
    public <T> T accept(SqlVisitor<T> visitor) {
        return visitor.visitStar(this);
    }

    @Override
    public String toString() {
        return table != null ? table + ".*" : "*";
    }
}

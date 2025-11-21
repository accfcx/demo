package com.accfcx.dsl.sql.parser.ast;

/**
 * 列引用表达式
 */
public class ColumnExpr extends SqlNode {
    private final String table;  // 可选的表名/别名
    private final String column;

    public ColumnExpr(String table, String column) {
        this.table = table;
        this.column = column;
    }

    public ColumnExpr(String column) {
        this(null, column);
    }

    public String getTable() {
        return table;
    }

    public String getColumn() {
        return column;
    }

    public String getFullName() {
        return table != null ? table + "." + column : column;
    }

    @Override
    public <T> T accept(SqlVisitor<T> visitor) {
        return visitor.visitColumn(this);
    }

    @Override
    public String toString() {
        return getFullName();
    }
}

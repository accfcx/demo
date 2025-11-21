package com.accfcx.dsl.sql.parser.ast;

/**
 * JOIN表引用
 */
public class JoinRef extends TableRef {
    public enum JoinType {
        INNER,
        LEFT,
        RIGHT,
        FULL,
        CROSS
    }

    private final TableRef left;
    private final JoinType joinType;
    private final TableRef right;
    private final SqlNode condition;

    public JoinRef(TableRef left, JoinType joinType, TableRef right, SqlNode condition) {
        this.left = left;
        this.joinType = joinType;
        this.right = right;
        this.condition = condition;
    }

    public TableRef getLeft() {
        return left;
    }

    public JoinType getJoinType() {
        return joinType;
    }

    public TableRef getRight() {
        return right;
    }

    public SqlNode getCondition() {
        return condition;
    }

    @Override
    public String getAlias() {
        return null; // JOIN本身没有别名
    }

    @Override
    public String toString() {
        return left + " " + joinType + " JOIN " + right + " ON " + condition;
    }
}

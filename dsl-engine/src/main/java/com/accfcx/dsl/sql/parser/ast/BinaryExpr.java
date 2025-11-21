package com.accfcx.dsl.sql.parser.ast;

/**
 * 二元表达式
 */
public class BinaryExpr extends SqlNode {
    public enum Op {
        // 算术
        PLUS, MINUS, MULTIPLY, DIVIDE, MODULO, CONCAT,
        // 比较
        EQ, NE, LT, LE, GT, GE,
        // 逻辑
        AND, OR
    }

    private final SqlNode left;
    private final Op operator;
    private final SqlNode right;

    public BinaryExpr(SqlNode left, Op operator, SqlNode right) {
        this.left = left;
        this.operator = operator;
        this.right = right;
    }

    public SqlNode getLeft() {
        return left;
    }

    public Op getOperator() {
        return operator;
    }

    public SqlNode getRight() {
        return right;
    }

    @Override
    public <T> T accept(SqlVisitor<T> visitor) {
        return visitor.visitBinary(this);
    }

    @Override
    public String toString() {
        return "(" + left + " " + operator + " " + right + ")";
    }
}

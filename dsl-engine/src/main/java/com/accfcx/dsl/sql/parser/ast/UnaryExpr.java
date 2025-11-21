package com.accfcx.dsl.sql.parser.ast;

/**
 * 一元表达式
 */
public class UnaryExpr extends SqlNode {
    public enum Op {
        NOT, MINUS
    }

    private final Op operator;
    private final SqlNode operand;

    public UnaryExpr(Op operator, SqlNode operand) {
        this.operator = operator;
        this.operand = operand;
    }

    public Op getOperator() {
        return operator;
    }

    public SqlNode getOperand() {
        return operand;
    }

    @Override
    public <T> T accept(SqlVisitor<T> visitor) {
        return visitor.visitUnary(this);
    }

    @Override
    public String toString() {
        return operator + " " + operand;
    }
}

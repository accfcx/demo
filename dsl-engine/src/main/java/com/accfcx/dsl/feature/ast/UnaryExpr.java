package com.accfcx.dsl.feature.ast;

import com.accfcx.dsl.feature.lexer.TokenType;

/**
 * 一元表达式
 * Unary expression: op operand
 */
public class UnaryExpr extends AstNode {
    private final TokenType operator;
    private final AstNode operand;

    public UnaryExpr(TokenType operator, AstNode operand) {
        this.operator = operator;
        this.operand = operand;
    }

    public TokenType getOperator() {
        return operator;
    }

    public AstNode getOperand() {
        return operand;
    }

    @Override
    public <T> T accept(AstVisitor<T> visitor) {
        return visitor.visitUnary(this);
    }

    @Override
    public String toString() {
        return "(" + operator + " " + operand + ")";
    }
}

package com.accfcx.dsl.feature.ast;

import com.accfcx.dsl.feature.lexer.TokenType;

/**
 * 二元表达式
 * Binary expression: left op right
 */
public class BinaryExpr extends AstNode {
    private final AstNode left;
    private final TokenType operator;
    private final AstNode right;

    public BinaryExpr(AstNode left, TokenType operator, AstNode right) {
        this.left = left;
        this.operator = operator;
        this.right = right;
    }

    public AstNode getLeft() {
        return left;
    }

    public TokenType getOperator() {
        return operator;
    }

    public AstNode getRight() {
        return right;
    }

    @Override
    public <T> T accept(AstVisitor<T> visitor) {
        return visitor.visitBinary(this);
    }

    @Override
    public String toString() {
        return "(" + left + " " + operator + " " + right + ")";
    }
}

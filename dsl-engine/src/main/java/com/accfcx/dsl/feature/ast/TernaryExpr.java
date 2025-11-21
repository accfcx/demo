package com.accfcx.dsl.feature.ast;

/**
 * 三元表达式
 * Ternary expression: condition ? thenBranch : elseBranch
 */
public class TernaryExpr extends AstNode {
    private final AstNode condition;
    private final AstNode thenBranch;
    private final AstNode elseBranch;

    public TernaryExpr(AstNode condition, AstNode thenBranch, AstNode elseBranch) {
        this.condition = condition;
        this.thenBranch = thenBranch;
        this.elseBranch = elseBranch;
    }

    public AstNode getCondition() {
        return condition;
    }

    public AstNode getThenBranch() {
        return thenBranch;
    }

    public AstNode getElseBranch() {
        return elseBranch;
    }

    @Override
    public <T> T accept(AstVisitor<T> visitor) {
        return visitor.visitTernary(this);
    }

    @Override
    public String toString() {
        return "(" + condition + " ? " + thenBranch + " : " + elseBranch + ")";
    }
}

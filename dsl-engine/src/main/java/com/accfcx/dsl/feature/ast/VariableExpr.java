package com.accfcx.dsl.feature.ast;

/**
 * 变量表达式
 * Variable reference expression
 */
public class VariableExpr extends AstNode {
    private final String name;

    public VariableExpr(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }

    @Override
    public <T> T accept(AstVisitor<T> visitor) {
        return visitor.visitVariable(this);
    }

    @Override
    public String toString() {
        return name;
    }
}

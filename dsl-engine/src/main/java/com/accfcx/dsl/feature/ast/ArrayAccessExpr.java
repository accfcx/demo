package com.accfcx.dsl.feature.ast;

/**
 * 数组访问表达式
 * Array access expression: array[index]
 */
public class ArrayAccessExpr extends AstNode {
    private final AstNode array;
    private final AstNode index;

    public ArrayAccessExpr(AstNode array, AstNode index) {
        this.array = array;
        this.index = index;
    }

    public AstNode getArray() {
        return array;
    }

    public AstNode getIndex() {
        return index;
    }

    @Override
    public <T> T accept(AstVisitor<T> visitor) {
        return visitor.visitArrayAccess(this);
    }

    @Override
    public String toString() {
        return array + "[" + index + "]";
    }
}

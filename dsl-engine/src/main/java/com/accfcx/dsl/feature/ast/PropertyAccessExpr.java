package com.accfcx.dsl.feature.ast;

/**
 * 属性访问表达式
 * Property access expression: object.property
 */
public class PropertyAccessExpr extends AstNode {
    private final AstNode object;
    private final String property;

    public PropertyAccessExpr(AstNode object, String property) {
        this.object = object;
        this.property = property;
    }

    public AstNode getObject() {
        return object;
    }

    public String getProperty() {
        return property;
    }

    @Override
    public <T> T accept(AstVisitor<T> visitor) {
        return visitor.visitPropertyAccess(this);
    }

    @Override
    public String toString() {
        return object + "." + property;
    }
}

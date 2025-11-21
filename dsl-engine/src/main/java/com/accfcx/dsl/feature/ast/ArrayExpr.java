package com.accfcx.dsl.feature.ast;

import java.util.List;

/**
 * 数组字面量表达式
 * Array literal expression: [elem1, elem2, ...]
 */
public class ArrayExpr extends AstNode {
    private final List<AstNode> elements;

    public ArrayExpr(List<AstNode> elements) {
        this.elements = elements;
    }

    public List<AstNode> getElements() {
        return elements;
    }

    @Override
    public <T> T accept(AstVisitor<T> visitor) {
        return visitor.visitArray(this);
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < elements.size(); i++) {
            if (i > 0) sb.append(", ");
            sb.append(elements.get(i));
        }
        sb.append("]");
        return sb.toString();
    }
}

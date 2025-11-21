package com.accfcx.dsl.feature.ast;

import java.util.List;

/**
 * 函数调用表达式
 * Function call expression: func(arg1, arg2, ...)
 */
public class CallExpr extends AstNode {
    private final AstNode callee;
    private final List<AstNode> arguments;

    public CallExpr(AstNode callee, List<AstNode> arguments) {
        this.callee = callee;
        this.arguments = arguments;
    }

    public AstNode getCallee() {
        return callee;
    }

    public List<AstNode> getArguments() {
        return arguments;
    }

    @Override
    public <T> T accept(AstVisitor<T> visitor) {
        return visitor.visitCall(this);
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append(callee).append("(");
        for (int i = 0; i < arguments.size(); i++) {
            if (i > 0) sb.append(", ");
            sb.append(arguments.get(i));
        }
        sb.append(")");
        return sb.toString();
    }
}

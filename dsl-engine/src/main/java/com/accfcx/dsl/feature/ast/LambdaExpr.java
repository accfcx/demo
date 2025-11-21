package com.accfcx.dsl.feature.ast;

import java.util.List;

/**
 * Lambda表达式
 * Lambda expression: lambda(x, y) -> x + y 或 (x, y) -> x + y
 */
public class LambdaExpr extends AstNode {
    private final List<String> parameters;
    private final AstNode body;

    public LambdaExpr(List<String> parameters, AstNode body) {
        this.parameters = parameters;
        this.body = body;
    }

    public List<String> getParameters() {
        return parameters;
    }

    public AstNode getBody() {
        return body;
    }

    @Override
    public <T> T accept(AstVisitor<T> visitor) {
        return visitor.visitLambda(this);
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder("lambda(");
        for (int i = 0; i < parameters.size(); i++) {
            if (i > 0) sb.append(", ");
            sb.append(parameters.get(i));
        }
        sb.append(") -> ").append(body);
        return sb.toString();
    }
}

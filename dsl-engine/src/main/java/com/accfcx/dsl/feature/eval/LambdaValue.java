package com.accfcx.dsl.feature.eval;

import com.accfcx.dsl.feature.ast.AstNode;
import com.accfcx.dsl.feature.ast.LambdaExpr;

import java.util.List;

/**
 * Lambda运行时值
 * Runtime value for lambda expressions
 */
public class LambdaValue {
    private final List<String> parameters;
    private final AstNode body;
    private final EvalContext closure;

    public LambdaValue(LambdaExpr expr, EvalContext closure) {
        this.parameters = expr.getParameters();
        this.body = expr.getBody();
        this.closure = closure;
    }

    public LambdaValue(List<String> parameters, AstNode body, EvalContext closure) {
        this.parameters = parameters;
        this.body = body;
        this.closure = closure;
    }

    public Object call(List<Object> args, EvalContext evalContext) {
        // 创建新的作用域，继承闭包环境
        EvalContext localContext = closure.createChild();

        // 绑定参数
        for (int i = 0; i < parameters.size(); i++) {
            Object value = i < args.size() ? args.get(i) : null;
            localContext.setVariable(parameters.get(i), value);
        }

        // 使用原来的求值器上下文进行求值
        Evaluator evaluator = new Evaluator(localContext);
        return evaluator.evaluate(body);
    }

    public List<String> getParameters() {
        return parameters;
    }

    public AstNode getBody() {
        return body;
    }

    @Override
    public String toString() {
        return "lambda(" + String.join(", ", parameters) + ") -> ...";
    }
}

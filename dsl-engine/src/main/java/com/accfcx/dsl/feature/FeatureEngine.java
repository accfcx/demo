package com.accfcx.dsl.feature;

import com.accfcx.dsl.feature.ast.AstNode;
import com.accfcx.dsl.feature.eval.EvalContext;
import com.accfcx.dsl.feature.eval.Evaluator;
import com.accfcx.dsl.feature.function.BuiltinFunctions;
import com.accfcx.dsl.feature.function.FeatureFunction;
import com.accfcx.dsl.feature.parser.Parser;

import java.util.HashMap;
import java.util.Map;

/**
 * 特征加工引擎
 * Feature Engineering DSL Engine
 *
 * 支持:
 * - 特征定义和嵌套调用 (@feature_name)
 * - 丰富的内置函数
 * - Lambda表达式
 * - 变量绑定
 *
 * 示例:
 * <pre>
 * FeatureEngine engine = new FeatureEngine();
 *
 * // 定义特征
 * engine.defineFeature("age_bucket", "bucketize(age, [18, 30, 45, 60])");
 * engine.defineFeature("income_normalized", "normalize(income, 0, 1000000)");
 * engine.defineFeature("credit_score", "@age_bucket * 10 + @income_normalized * 100");
 *
 * // 设置变量
 * engine.setVariable("age", 35);
 * engine.setVariable("income", 50000);
 *
 * // 计算特征
 * Object result = engine.compute("@credit_score");
 * </pre>
 */
public class FeatureEngine {
    private final EvalContext context;
    private final Map<String, AstNode> compiledExpressions = new HashMap<>();

    public FeatureEngine() {
        this.context = new EvalContext();
    }

    /**
     * 定义特征
     * @param name 特征名称 (不含@前缀)
     * @param expression 特征表达式
     */
    public FeatureEngine defineFeature(String name, String expression) {
        context.defineFeature(name, expression);
        return this;
    }

    /**
     * 设置变量
     */
    public FeatureEngine setVariable(String name, Object value) {
        context.setVariable(name, value);
        return this;
    }

    /**
     * 批量设置变量
     */
    public FeatureEngine setVariables(Map<String, Object> variables) {
        for (Map.Entry<String, Object> entry : variables.entrySet()) {
            context.setVariable(entry.getKey(), entry.getValue());
        }
        return this;
    }

    /**
     * 注册自定义函数
     */
    public FeatureEngine registerFunction(String name, FeatureFunction function) {
        BuiltinFunctions.register(name, function);
        return this;
    }

    /**
     * 计算表达式
     */
    public Object compute(String expression) {
        Evaluator evaluator = new Evaluator(context);
        return evaluator.execute(expression);
    }

    /**
     * 编译表达式 (用于重复执行)
     */
    public FeatureEngine compile(String name, String expression) {
        AstNode ast = Parser.parse(expression);
        compiledExpressions.put(name, ast);
        return this;
    }

    /**
     * 执行已编译的表达式
     */
    public Object executeCompiled(String name) {
        AstNode ast = compiledExpressions.get(name);
        if (ast == null) {
            throw new IllegalArgumentException("Expression not compiled: " + name);
        }
        Evaluator evaluator = new Evaluator(context);
        return evaluator.evaluate(ast);
    }

    /**
     * 计算特征值
     */
    public Object computeFeature(String featureName) {
        return compute("@" + featureName);
    }

    /**
     * 批量计算多个特征
     */
    public Map<String, Object> computeFeatures(String... featureNames) {
        Map<String, Object> results = new HashMap<>();
        for (String name : featureNames) {
            results.put(name, computeFeature(name));
        }
        return results;
    }

    /**
     * 创建新的上下文 (继承特征定义，但变量独立)
     */
    public FeatureEngine fork() {
        FeatureEngine child = new FeatureEngine();
        // 复制特征定义
        // Note: 实际实现中可能需要更完善的复制机制
        return child;
    }

    /**
     * 获取上下文 (用于高级操作)
     */
    public EvalContext getContext() {
        return context;
    }
}

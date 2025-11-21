package com.accfcx.dsl.feature.eval;

import com.accfcx.dsl.feature.ast.AstNode;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * 求值上下文
 * Evaluation context for variables, features, and functions
 */
public class EvalContext {
    private final EvalContext parent;
    private final Map<String, Object> variables = new HashMap<>();
    private final Map<String, FeatureDefinition> features = new HashMap<>();
    private final Set<String> evaluatingFeatures = new HashSet<>(); // 防止循环依赖

    public EvalContext() {
        this.parent = null;
    }

    public EvalContext(EvalContext parent) {
        this.parent = parent;
    }

    public EvalContext createChild() {
        return new EvalContext(this);
    }

    // 变量操作
    public void setVariable(String name, Object value) {
        variables.put(name, value);
    }

    public Object getVariable(String name) {
        if (variables.containsKey(name)) {
            return variables.get(name);
        }
        if (parent != null) {
            return parent.getVariable(name);
        }
        throw new EvalException("Undefined variable: " + name);
    }

    public boolean hasVariable(String name) {
        if (variables.containsKey(name)) {
            return true;
        }
        return parent != null && parent.hasVariable(name);
    }

    // 特征操作
    public void defineFeature(String name, String expression) {
        features.put(name, new FeatureDefinition(name, expression));
    }

    public void defineFeature(String name, AstNode ast) {
        features.put(name, new FeatureDefinition(name, ast));
    }

    public FeatureDefinition getFeature(String name) {
        if (features.containsKey(name)) {
            return features.get(name);
        }
        if (parent != null) {
            return parent.getFeature(name);
        }
        return null;
    }

    public boolean hasFeature(String name) {
        if (features.containsKey(name)) {
            return true;
        }
        return parent != null && parent.hasFeature(name);
    }

    // 循环依赖检测
    public boolean isEvaluatingFeature(String name) {
        if (evaluatingFeatures.contains(name)) {
            return true;
        }
        return parent != null && parent.isEvaluatingFeature(name);
    }

    public void markEvaluatingFeature(String name) {
        evaluatingFeatures.add(name);
    }

    public void unmarkEvaluatingFeature(String name) {
        evaluatingFeatures.remove(name);
    }

    /**
     * 特征定义
     */
    public static class FeatureDefinition {
        private final String name;
        private final String expression;
        private AstNode cachedAst;

        public FeatureDefinition(String name, String expression) {
            this.name = name;
            this.expression = expression;
        }

        public FeatureDefinition(String name, AstNode ast) {
            this.name = name;
            this.expression = null;
            this.cachedAst = ast;
        }

        public String getName() {
            return name;
        }

        public String getExpression() {
            return expression;
        }

        public AstNode getCachedAst() {
            return cachedAst;
        }

        public void setCachedAst(AstNode cachedAst) {
            this.cachedAst = cachedAst;
        }
    }
}

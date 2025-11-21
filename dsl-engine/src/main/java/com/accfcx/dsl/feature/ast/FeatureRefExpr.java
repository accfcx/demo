package com.accfcx.dsl.feature.ast;

/**
 * 特征引用表达式
 * Feature reference expression: @feature_name
 * 支持嵌套调用其它特征加工
 */
public class FeatureRefExpr extends AstNode {
    private final String featureName;

    public FeatureRefExpr(String featureName) {
        this.featureName = featureName;
    }

    public String getFeatureName() {
        return featureName;
    }

    @Override
    public <T> T accept(AstVisitor<T> visitor) {
        return visitor.visitFeatureRef(this);
    }

    @Override
    public String toString() {
        return "@" + featureName;
    }
}

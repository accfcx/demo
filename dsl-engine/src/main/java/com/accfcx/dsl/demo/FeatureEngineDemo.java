package com.accfcx.dsl.demo;

import com.accfcx.dsl.feature.FeatureEngine;

import java.util.HashMap;
import java.util.Map;

/**
 * DSL特征加工引擎示例
 * Feature Engineering DSL Demo
 */
public class FeatureEngineDemo {

    public static void main(String[] args) {
        System.out.println("=== DSL Feature Engine Demo ===\n");

        // 示例1: 基本运算
        basicOperations();

        // 示例2: 特征定义和嵌套调用
        featureDerivation();

        // 示例3: 集合操作和Lambda
        collectionOperations();

        // 示例4: 特征工程函数
        featureEngineeringFunctions();

        // 示例5: 复杂特征衍生
        complexFeatureDerivation();
    }

    private static void basicOperations() {
        System.out.println("--- 1. Basic Operations ---");

        FeatureEngine engine = new FeatureEngine();

        // 算术运算
        System.out.println("1 + 2 * 3 = " + engine.compute("1 + 2 * 3"));
        System.out.println("10 / 3 = " + engine.compute("10 / 3"));
        System.out.println("2 ** 10 = " + engine.compute("2 ** 10"));

        // 变量
        engine.setVariable("x", 10);
        engine.setVariable("y", 20);
        System.out.println("x + y = " + engine.compute("x + y"));

        // 条件表达式
        System.out.println("x > 5 ? 'large' : 'small' = " + engine.compute("x > 5 ? 'large' : 'small'"));

        // Let绑定
        System.out.println("let a = 5, b = 10 in a * b = " + engine.compute("let a = 5, b = 10 in a * b"));

        System.out.println();
    }

    private static void featureDerivation() {
        System.out.println("--- 2. Feature Derivation with Nested Calls ---");

        FeatureEngine engine = new FeatureEngine();

        // 设置原始数据
        engine.setVariable("age", 35);
        engine.setVariable("income", 75000);
        engine.setVariable("credit_history", 8);
        engine.setVariable("debt", 15000);

        // 定义基础特征
        engine.defineFeature("age_group", "bucketize(age, [18, 25, 35, 45, 55, 65])");
        engine.defineFeature("income_level", "bucketize(income, [30000, 50000, 80000, 120000])");
        engine.defineFeature("debt_ratio", "debt / income");

        // 定义衍生特征 - 引用其他特征
        engine.defineFeature("risk_factor",
            "@age_group * 0.1 + @income_level * 0.3 + (1 - @debt_ratio) * 0.6");

        // 定义复合特征 - 嵌套引用
        engine.defineFeature("credit_score",
            "(@risk_factor * 100 + credit_history * 50) * (1 - @debt_ratio * 0.5)");

        // 计算特征
        System.out.println("Raw data: age=35, income=75000, debt=15000, credit_history=8");
        System.out.println("@age_group = " + engine.computeFeature("age_group"));
        System.out.println("@income_level = " + engine.computeFeature("income_level"));
        System.out.println("@debt_ratio = " + engine.computeFeature("debt_ratio"));
        System.out.println("@risk_factor = " + engine.computeFeature("risk_factor"));
        System.out.println("@credit_score = " + engine.computeFeature("credit_score"));

        // 批量计算
        Map<String, Object> features = engine.computeFeatures(
            "age_group", "income_level", "debt_ratio", "risk_factor", "credit_score");
        System.out.println("\nBatch compute: " + features);

        System.out.println();
    }

    private static void collectionOperations() {
        System.out.println("--- 3. Collection Operations & Lambda ---");

        FeatureEngine engine = new FeatureEngine();

        // 数组操作
        engine.setVariable("scores", new double[]{85, 92, 78, 95, 88});

        System.out.println("scores = [85, 92, 78, 95, 88]");
        System.out.println("sum(scores) = " + engine.compute("sum([85, 92, 78, 95, 88])"));
        System.out.println("avg(scores) = " + engine.compute("avg([85, 92, 78, 95, 88])"));
        System.out.println("max(scores) = " + engine.compute("max([85, 92, 78, 95, 88])"));
        System.out.println("min(scores) = " + engine.compute("min([85, 92, 78, 95, 88])"));

        // Lambda和高阶函数
        System.out.println("\n-- Lambda & Higher-order Functions --");
        System.out.println("map([1,2,3], (x) -> x * 2) = " + engine.compute("map([1,2,3], lambda(x) -> x * 2)"));
        System.out.println("filter([1,2,3,4,5], (x) -> x > 2) = " +
            engine.compute("filter([1,2,3,4,5], lambda(x) -> x > 2)"));
        System.out.println("reduce([1,2,3,4], 0, (acc, x) -> acc + x) = " +
            engine.compute("reduce([1,2,3,4], 0, lambda(acc, x) -> acc + x)"));

        // 链式操作
        System.out.println("\n-- Chained Operations --");
        String expr = "reduce(map(filter([1,2,3,4,5,6,7,8,9,10], lambda(x) -> x % 2 == 0), " +
                     "lambda(x) -> x * x), 0, lambda(acc, x) -> acc + x)";
        System.out.println("Sum of squares of even numbers (1-10): " + engine.compute(expr));

        System.out.println();
    }

    private static void featureEngineeringFunctions() {
        System.out.println("--- 4. Feature Engineering Functions ---");

        FeatureEngine engine = new FeatureEngine();

        // 数值归一化
        System.out.println("normalize(75, 0, 100) = " + engine.compute("normalize(75, 0, 100)"));

        // 标准化
        System.out.println("standardize(75, 50, 10) = " + engine.compute("standardize(75, 50, 10)"));

        // 分桶
        System.out.println("bucketize(35, [18, 25, 35, 45, 60]) = " +
            engine.compute("bucketize(35, [18, 25, 35, 45, 60])"));

        // One-hot编码
        System.out.println("onehot('B', ['A', 'B', 'C', 'D']) = " +
            engine.compute("onehot('B', ['A', 'B', 'C', 'D'])"));

        // 字符串函数
        System.out.println("\n-- String Functions --");
        System.out.println("upper('hello') = " + engine.compute("upper('hello')"));
        System.out.println("lower('WORLD') = " + engine.compute("lower('WORLD')"));
        System.out.println("substr('feature', 0, 4) = " + engine.compute("substr('feature', 0, 4)"));
        System.out.println("split('a,b,c', ',') = " + engine.compute("split('a,b,c', ',')"));
        System.out.println("join(['a','b','c'], '-') = " + engine.compute("join(['a','b','c'], '-')"));

        System.out.println();
    }

    private static void complexFeatureDerivation() {
        System.out.println("--- 5. Complex Feature Derivation (E-commerce Example) ---");

        FeatureEngine engine = new FeatureEngine();

        // 用户行为数据
        engine.setVariable("page_views", 150);
        engine.setVariable("cart_adds", 12);
        engine.setVariable("purchases", 3);
        engine.setVariable("total_spend", 450.0);
        engine.setVariable("days_since_last_visit", 5);
        engine.setVariable("account_age_days", 365);

        // 基础转化率特征
        engine.defineFeature("view_to_cart_rate", "cart_adds / page_views");
        engine.defineFeature("cart_to_purchase_rate", "purchases / cart_adds");
        engine.defineFeature("overall_conversion", "purchases / page_views");

        // 用户价值特征
        engine.defineFeature("avg_order_value", "total_spend / purchases");
        engine.defineFeature("spend_per_view", "total_spend / page_views");

        // 活跃度特征
        engine.defineFeature("recency_score",
            "normalize(30 - min(days_since_last_visit, 30), 0, 30)");
        engine.defineFeature("tenure_score",
            "min(account_age_days / 365, 1)");

        // 综合用户评分 - 多特征组合
        engine.defineFeature("user_value_score",
            "(@overall_conversion * 30 + " +
            "@avg_order_value / 100 * 25 + " +
            "@recency_score * 25 + " +
            "@tenure_score * 20) * 10");

        // 用户分群
        engine.defineFeature("user_segment",
            "@user_value_score >= 70 ? 'VIP' : " +
            "(@user_value_score >= 40 ? 'Active' : 'Casual')");

        // 输出所有特征
        System.out.println("Input data:");
        System.out.println("  page_views=150, cart_adds=12, purchases=3");
        System.out.println("  total_spend=450, days_since_last_visit=5, account_age_days=365");
        System.out.println("\nDerived features:");
        System.out.println("  @view_to_cart_rate = " + engine.computeFeature("view_to_cart_rate"));
        System.out.println("  @cart_to_purchase_rate = " + engine.computeFeature("cart_to_purchase_rate"));
        System.out.println("  @overall_conversion = " + engine.computeFeature("overall_conversion"));
        System.out.println("  @avg_order_value = " + engine.computeFeature("avg_order_value"));
        System.out.println("  @recency_score = " + engine.computeFeature("recency_score"));
        System.out.println("  @tenure_score = " + engine.computeFeature("tenure_score"));
        System.out.println("  @user_value_score = " + engine.computeFeature("user_value_score"));
        System.out.println("  @user_segment = " + engine.computeFeature("user_segment"));

        System.out.println();
    }
}

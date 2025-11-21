package com.accfcx.dsl.feature.function;

import com.accfcx.dsl.feature.eval.EvalContext;

import java.util.List;

/**
 * 内置函数接口
 * Interface for built-in functions
 */
@FunctionalInterface
public interface FeatureFunction {
    /**
     * 执行函数
     * @param args 参数列表
     * @param context 执行上下文
     * @return 函数结果
     */
    Object call(List<Object> args, EvalContext context);
}

package com.accfcx.dsl.feature.eval;

/**
 * 求值异常
 */
public class EvalException extends RuntimeException {
    public EvalException(String message) {
        super(message);
    }

    public EvalException(String message, Throwable cause) {
        super(message, cause);
    }
}

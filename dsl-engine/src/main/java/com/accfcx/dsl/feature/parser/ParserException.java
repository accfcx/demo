package com.accfcx.dsl.feature.parser;

import com.accfcx.dsl.feature.lexer.Token;

/**
 * 语法解析异常
 */
public class ParserException extends RuntimeException {
    private final Token token;

    public ParserException(String message, Token token) {
        super(String.format("[%d:%d] %s at '%s'",
            token.getLine(), token.getColumn(), message, token.getValue()));
        this.token = token;
    }

    public Token getToken() {
        return token;
    }
}

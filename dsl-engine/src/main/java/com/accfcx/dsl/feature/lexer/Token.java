package com.accfcx.dsl.feature.lexer;

/**
 * DSL词法单元
 * Token class representing a lexical unit
 */
public class Token {
    private final TokenType type;
    private final Object value;
    private final int line;
    private final int column;

    public Token(TokenType type, Object value, int line, int column) {
        this.type = type;
        this.value = value;
        this.line = line;
        this.column = column;
    }

    public TokenType getType() {
        return type;
    }

    public Object getValue() {
        return value;
    }

    public int getLine() {
        return line;
    }

    public int getColumn() {
        return column;
    }

    @Override
    public String toString() {
        return String.format("Token(%s, %s, %d:%d)", type, value, line, column);
    }
}

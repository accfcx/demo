package com.accfcx.dsl.feature.lexer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * DSL词法分析器
 * Lexer for tokenizing DSL expressions
 */
public class Lexer {
    private final String source;
    private final List<Token> tokens = new ArrayList<>();
    private int start = 0;
    private int current = 0;
    private int line = 1;
    private int column = 1;

    private static final Map<String, TokenType> KEYWORDS = new HashMap<>();

    static {
        KEYWORDS.put("true", TokenType.BOOLEAN);
        KEYWORDS.put("false", TokenType.BOOLEAN);
        KEYWORDS.put("null", TokenType.NULL);
        KEYWORDS.put("and", TokenType.AND);
        KEYWORDS.put("or", TokenType.OR);
        KEYWORDS.put("not", TokenType.NOT);
        KEYWORDS.put("if", TokenType.IF);
        KEYWORDS.put("else", TokenType.ELSE);
        KEYWORDS.put("let", TokenType.LET);
        KEYWORDS.put("in", TokenType.IN);
        KEYWORDS.put("lambda", TokenType.LAMBDA);
    }

    public Lexer(String source) {
        this.source = source;
    }

    public List<Token> tokenize() {
        while (!isAtEnd()) {
            start = current;
            scanToken();
        }
        tokens.add(new Token(TokenType.EOF, null, line, column));
        return tokens;
    }

    private void scanToken() {
        char c = advance();
        switch (c) {
            case '(': addToken(TokenType.LPAREN); break;
            case ')': addToken(TokenType.RPAREN); break;
            case '[': addToken(TokenType.LBRACKET); break;
            case ']': addToken(TokenType.RBRACKET); break;
            case '{': addToken(TokenType.LBRACE); break;
            case '}': addToken(TokenType.RBRACE); break;
            case ',': addToken(TokenType.COMMA); break;
            case '.': addToken(TokenType.DOT); break;
            case ':': addToken(TokenType.COLON); break;
            case ';': addToken(TokenType.SEMICOLON); break;
            case '?': addToken(TokenType.QUESTION); break;
            case '~': addToken(TokenType.BIT_NOT); break;
            case '^': addToken(TokenType.BIT_XOR); break;

            case '+': addToken(TokenType.PLUS); break;
            case '-':
                if (match('>')) {
                    addToken(TokenType.ARROW);
                } else {
                    addToken(TokenType.MINUS);
                }
                break;
            case '*':
                if (match('*')) {
                    addToken(TokenType.POWER);
                } else {
                    addToken(TokenType.MULTIPLY);
                }
                break;
            case '/':
                if (match('/')) {
                    // 单行注释
                    while (peek() != '\n' && !isAtEnd()) advance();
                } else if (match('*')) {
                    // 多行注释
                    blockComment();
                } else {
                    addToken(TokenType.DIVIDE);
                }
                break;
            case '%': addToken(TokenType.MODULO); break;

            case '=':
                if (match('=')) {
                    addToken(TokenType.EQ);
                } else {
                    addToken(TokenType.ASSIGN);
                }
                break;
            case '!':
                if (match('=')) {
                    addToken(TokenType.NE);
                } else {
                    addToken(TokenType.NOT);
                }
                break;
            case '<':
                if (match('=')) {
                    addToken(TokenType.LE);
                } else if (match('<')) {
                    addToken(TokenType.LEFT_SHIFT);
                } else {
                    addToken(TokenType.LT);
                }
                break;
            case '>':
                if (match('=')) {
                    addToken(TokenType.GE);
                } else if (match('>')) {
                    addToken(TokenType.RIGHT_SHIFT);
                } else {
                    addToken(TokenType.GT);
                }
                break;
            case '&':
                if (match('&')) {
                    addToken(TokenType.AND);
                } else {
                    addToken(TokenType.BIT_AND);
                }
                break;
            case '|':
                if (match('|')) {
                    addToken(TokenType.OR);
                } else {
                    addToken(TokenType.BIT_OR);
                }
                break;

            case '@':
                featureRef();
                break;

            case '"':
            case '\'':
                string(c);
                break;

            case ' ':
            case '\r':
            case '\t':
                // 忽略空白
                break;
            case '\n':
                line++;
                column = 1;
                break;

            default:
                if (isDigit(c)) {
                    number();
                } else if (isAlpha(c)) {
                    identifier();
                } else {
                    throw new LexerException("Unexpected character: " + c, line, column);
                }
                break;
        }
    }

    private void blockComment() {
        while (!isAtEnd()) {
            if (peek() == '*' && peekNext() == '/') {
                advance();
                advance();
                return;
            }
            if (peek() == '\n') {
                line++;
                column = 1;
            }
            advance();
        }
        throw new LexerException("Unterminated block comment", line, column);
    }

    private void featureRef() {
        while (isAlphaNumeric(peek()) || peek() == '_') advance();
        String name = source.substring(start + 1, current); // 跳过@
        addToken(TokenType.FEATURE_REF, name);
    }

    private void string(char quote) {
        StringBuilder sb = new StringBuilder();
        while (peek() != quote && !isAtEnd()) {
            if (peek() == '\n') {
                line++;
                column = 1;
            }
            if (peek() == '\\') {
                advance();
                char escaped = advance();
                switch (escaped) {
                    case 'n': sb.append('\n'); break;
                    case 't': sb.append('\t'); break;
                    case 'r': sb.append('\r'); break;
                    case '\\': sb.append('\\'); break;
                    case '"': sb.append('"'); break;
                    case '\'': sb.append('\''); break;
                    default: sb.append(escaped); break;
                }
            } else {
                sb.append(advance());
            }
        }

        if (isAtEnd()) {
            throw new LexerException("Unterminated string", line, column);
        }

        advance(); // 消费闭合引号
        addToken(TokenType.STRING, sb.toString());
    }

    private void number() {
        while (isDigit(peek())) advance();

        // 小数部分
        if (peek() == '.' && isDigit(peekNext())) {
            advance(); // 消费 '.'
            while (isDigit(peek())) advance();
        }

        // 科学计数法
        if (peek() == 'e' || peek() == 'E') {
            advance();
            if (peek() == '+' || peek() == '-') advance();
            while (isDigit(peek())) advance();
        }

        String numStr = source.substring(start, current);
        if (numStr.contains(".") || numStr.contains("e") || numStr.contains("E")) {
            addToken(TokenType.NUMBER, Double.parseDouble(numStr));
        } else {
            addToken(TokenType.NUMBER, Long.parseLong(numStr));
        }
    }

    private void identifier() {
        while (isAlphaNumeric(peek()) || peek() == '_') advance();

        String text = source.substring(start, current);
        TokenType type = KEYWORDS.getOrDefault(text, TokenType.IDENTIFIER);

        if (type == TokenType.BOOLEAN) {
            addToken(type, Boolean.parseBoolean(text));
        } else if (type == TokenType.NULL) {
            addToken(type, null);
        } else {
            addToken(type, text);
        }
    }

    private boolean isAtEnd() {
        return current >= source.length();
    }

    private char advance() {
        column++;
        return source.charAt(current++);
    }

    private boolean match(char expected) {
        if (isAtEnd()) return false;
        if (source.charAt(current) != expected) return false;
        current++;
        column++;
        return true;
    }

    private char peek() {
        if (isAtEnd()) return '\0';
        return source.charAt(current);
    }

    private char peekNext() {
        if (current + 1 >= source.length()) return '\0';
        return source.charAt(current + 1);
    }

    private void addToken(TokenType type) {
        addToken(type, null);
    }

    private void addToken(TokenType type, Object value) {
        tokens.add(new Token(type, value, line, column - (current - start)));
    }

    private boolean isDigit(char c) {
        return c >= '0' && c <= '9';
    }

    private boolean isAlpha(char c) {
        return (c >= 'a' && c <= 'z') ||
               (c >= 'A' && c <= 'Z') ||
               c == '_';
    }

    private boolean isAlphaNumeric(char c) {
        return isAlpha(c) || isDigit(c);
    }
}

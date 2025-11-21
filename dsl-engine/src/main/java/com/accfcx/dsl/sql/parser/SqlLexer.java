package com.accfcx.dsl.sql.parser;

import java.util.*;

/**
 * SQL词法分析器
 */
public class SqlLexer {
    private final String source;
    private final List<SqlToken> tokens = new ArrayList<>();
    private int start = 0;
    private int current = 0;

    private static final Map<String, SqlTokenType> KEYWORDS = new HashMap<>();

    static {
        KEYWORDS.put("select", SqlTokenType.SELECT);
        KEYWORDS.put("from", SqlTokenType.FROM);
        KEYWORDS.put("where", SqlTokenType.WHERE);
        KEYWORDS.put("join", SqlTokenType.JOIN);
        KEYWORDS.put("left", SqlTokenType.LEFT);
        KEYWORDS.put("right", SqlTokenType.RIGHT);
        KEYWORDS.put("inner", SqlTokenType.INNER);
        KEYWORDS.put("outer", SqlTokenType.OUTER);
        KEYWORDS.put("full", SqlTokenType.FULL);
        KEYWORDS.put("cross", SqlTokenType.CROSS);
        KEYWORDS.put("on", SqlTokenType.ON);
        KEYWORDS.put("and", SqlTokenType.AND);
        KEYWORDS.put("or", SqlTokenType.OR);
        KEYWORDS.put("not", SqlTokenType.NOT);
        KEYWORDS.put("as", SqlTokenType.AS);
        KEYWORDS.put("order", SqlTokenType.ORDER);
        KEYWORDS.put("by", SqlTokenType.BY);
        KEYWORDS.put("asc", SqlTokenType.ASC);
        KEYWORDS.put("desc", SqlTokenType.DESC);
        KEYWORDS.put("group", SqlTokenType.GROUP);
        KEYWORDS.put("having", SqlTokenType.HAVING);
        KEYWORDS.put("limit", SqlTokenType.LIMIT);
        KEYWORDS.put("offset", SqlTokenType.OFFSET);
        KEYWORDS.put("distinct", SqlTokenType.DISTINCT);
        KEYWORDS.put("all", SqlTokenType.ALL);
        KEYWORDS.put("union", SqlTokenType.UNION);
        KEYWORDS.put("intersect", SqlTokenType.INTERSECT);
        KEYWORDS.put("except", SqlTokenType.EXCEPT);
        KEYWORDS.put("in", SqlTokenType.IN);
        KEYWORDS.put("between", SqlTokenType.BETWEEN);
        KEYWORDS.put("like", SqlTokenType.LIKE);
        KEYWORDS.put("is", SqlTokenType.IS);
        KEYWORDS.put("null", SqlTokenType.NULL);
        KEYWORDS.put("true", SqlTokenType.TRUE);
        KEYWORDS.put("false", SqlTokenType.FALSE);
        KEYWORDS.put("case", SqlTokenType.CASE);
        KEYWORDS.put("when", SqlTokenType.WHEN);
        KEYWORDS.put("then", SqlTokenType.THEN);
        KEYWORDS.put("else", SqlTokenType.ELSE);
        KEYWORDS.put("end", SqlTokenType.END);
        KEYWORDS.put("cast", SqlTokenType.CAST);
        KEYWORDS.put("count", SqlTokenType.COUNT);
        KEYWORDS.put("sum", SqlTokenType.SUM);
        KEYWORDS.put("avg", SqlTokenType.AVG);
        KEYWORDS.put("min", SqlTokenType.MIN);
        KEYWORDS.put("max", SqlTokenType.MAX);
    }

    public SqlLexer(String source) {
        this.source = source;
    }

    public List<SqlToken> tokenize() {
        while (!isAtEnd()) {
            start = current;
            scanToken();
        }
        tokens.add(new SqlToken(SqlTokenType.EOF, null, current));
        return tokens;
    }

    private void scanToken() {
        char c = advance();
        switch (c) {
            case '(': addToken(SqlTokenType.LPAREN); break;
            case ')': addToken(SqlTokenType.RPAREN); break;
            case ',': addToken(SqlTokenType.COMMA); break;
            case '.': addToken(SqlTokenType.DOT); break;
            case ';': addToken(SqlTokenType.SEMICOLON); break;
            case '*': addToken(SqlTokenType.STAR); break;
            case '+': addToken(SqlTokenType.PLUS); break;
            case '-':
                if (match('-')) {
                    // 单行注释
                    while (peek() != '\n' && !isAtEnd()) advance();
                } else {
                    addToken(SqlTokenType.MINUS);
                }
                break;
            case '/':
                if (match('*')) {
                    // 多行注释
                    blockComment();
                } else {
                    addToken(SqlTokenType.DIVIDE);
                }
                break;
            case '%': addToken(SqlTokenType.MODULO); break;
            case '=': addToken(SqlTokenType.EQ); break;
            case '!':
                if (match('=')) {
                    addToken(SqlTokenType.NE);
                } else {
                    throw new RuntimeException("Unexpected character: " + c);
                }
                break;
            case '<':
                if (match('=')) {
                    addToken(SqlTokenType.LE);
                } else if (match('>')) {
                    addToken(SqlTokenType.NE);
                } else {
                    addToken(SqlTokenType.LT);
                }
                break;
            case '>':
                if (match('=')) {
                    addToken(SqlTokenType.GE);
                } else {
                    addToken(SqlTokenType.GT);
                }
                break;
            case '|':
                if (match('|')) {
                    addToken(SqlTokenType.CONCAT);
                } else {
                    throw new RuntimeException("Unexpected character: " + c);
                }
                break;
            case '\'':
            case '"':
                string(c);
                break;
            case ' ':
            case '\r':
            case '\t':
            case '\n':
                // 忽略空白
                break;
            default:
                if (isDigit(c)) {
                    number();
                } else if (isAlpha(c)) {
                    identifier();
                } else {
                    throw new RuntimeException("Unexpected character: " + c);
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
            advance();
        }
        throw new RuntimeException("Unterminated block comment");
    }

    private void string(char quote) {
        StringBuilder sb = new StringBuilder();
        while (peek() != quote && !isAtEnd()) {
            if (peek() == quote && peekNext() == quote) {
                // 转义引号
                advance();
            }
            sb.append(advance());
        }
        if (isAtEnd()) {
            throw new RuntimeException("Unterminated string");
        }
        advance(); // 消费闭合引号
        addToken(SqlTokenType.STRING, sb.toString());
    }

    private void number() {
        while (isDigit(peek())) advance();
        if (peek() == '.' && isDigit(peekNext())) {
            advance();
            while (isDigit(peek())) advance();
        }
        String numStr = source.substring(start, current);
        if (numStr.contains(".")) {
            addToken(SqlTokenType.NUMBER, Double.parseDouble(numStr));
        } else {
            addToken(SqlTokenType.NUMBER, Long.parseLong(numStr));
        }
    }

    private void identifier() {
        while (isAlphaNumeric(peek()) || peek() == '_') advance();
        String text = source.substring(start, current);
        SqlTokenType type = KEYWORDS.getOrDefault(text.toLowerCase(), SqlTokenType.IDENTIFIER);
        addToken(type, text);
    }

    private boolean isAtEnd() {
        return current >= source.length();
    }

    private char advance() {
        return source.charAt(current++);
    }

    private boolean match(char expected) {
        if (isAtEnd()) return false;
        if (source.charAt(current) != expected) return false;
        current++;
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

    private void addToken(SqlTokenType type) {
        addToken(type, null);
    }

    private void addToken(SqlTokenType type, Object value) {
        tokens.add(new SqlToken(type, value, start));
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

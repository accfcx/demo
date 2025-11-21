package com.accfcx.dsl.feature.lexer;

/**
 * DSL词法单元类型
 * Token types for the DSL lexer
 */
public enum TokenType {
    // 字面量
    NUMBER,         // 数字: 123, 3.14
    STRING,         // 字符串: "hello", 'world'
    BOOLEAN,        // 布尔: true, false
    NULL,           // null

    // 标识符和关键字
    IDENTIFIER,     // 标识符: var_name, feature1

    // 操作符
    PLUS,           // +
    MINUS,          // -
    MULTIPLY,       // *
    DIVIDE,         // /
    MODULO,         // %
    POWER,          // **

    // 比较操作符
    EQ,             // ==
    NE,             // !=
    LT,             // <
    LE,             // <=
    GT,             // >
    GE,             // >=

    // 逻辑操作符
    AND,            // && 或 and
    OR,             // || 或 or
    NOT,            // ! 或 not

    // 位操作符
    BIT_AND,        // &
    BIT_OR,         // |
    BIT_XOR,        // ^
    BIT_NOT,        // ~
    LEFT_SHIFT,     // <<
    RIGHT_SHIFT,    // >>

    // 分隔符
    LPAREN,         // (
    RPAREN,         // )
    LBRACKET,       // [
    RBRACKET,       // ]
    LBRACE,         // {
    RBRACE,         // }
    COMMA,          // ,
    DOT,            // .
    COLON,          // :
    SEMICOLON,      // ;
    QUESTION,       // ?
    ARROW,          // ->

    // 赋值
    ASSIGN,         // =

    // 特殊
    FEATURE_REF,    // @feature_name 特征引用
    LAMBDA,         // lambda关键字
    IF,             // if
    ELSE,           // else
    LET,            // let
    IN,             // in

    // 结束
    EOF
}

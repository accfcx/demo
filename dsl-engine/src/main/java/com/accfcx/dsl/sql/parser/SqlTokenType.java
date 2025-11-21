package com.accfcx.dsl.sql.parser;

/**
 * SQL词法单元类型
 */
public enum SqlTokenType {
    // 关键字
    SELECT,
    FROM,
    WHERE,
    JOIN,
    LEFT,
    RIGHT,
    INNER,
    OUTER,
    FULL,
    CROSS,
    ON,
    AND,
    OR,
    NOT,
    AS,
    ORDER,
    BY,
    ASC,
    DESC,
    GROUP,
    HAVING,
    LIMIT,
    OFFSET,
    DISTINCT,
    ALL,
    UNION,
    INTERSECT,
    EXCEPT,
    IN,
    BETWEEN,
    LIKE,
    IS,
    NULL,
    TRUE,
    FALSE,
    CASE,
    WHEN,
    THEN,
    ELSE,
    END,
    CAST,
    COUNT,
    SUM,
    AVG,
    MIN,
    MAX,

    // 字面量
    NUMBER,
    STRING,
    IDENTIFIER,

    // 操作符
    STAR,           // *
    PLUS,           // +
    MINUS,          // -
    DIVIDE,         // /
    MODULO,         // %
    EQ,             // =
    NE,             // != 或 <>
    LT,             // <
    LE,             // <=
    GT,             // >
    GE,             // >=
    CONCAT,         // ||

    // 分隔符
    LPAREN,         // (
    RPAREN,         // )
    COMMA,          // ,
    DOT,            // .
    SEMICOLON,      // ;

    // 结束
    EOF
}

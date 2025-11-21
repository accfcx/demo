package com.accfcx.dsl.sql.parser.ast;

/**
 * SQL AST节点基类
 */
public abstract class SqlNode {
    public abstract <T> T accept(SqlVisitor<T> visitor);
}

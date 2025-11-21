package com.accfcx.dsl.feature.ast;

/**
 * AST节点基类
 * Base class for all AST nodes
 */
public abstract class AstNode {
    protected int line;
    protected int column;

    public int getLine() {
        return line;
    }

    public void setLine(int line) {
        this.line = line;
    }

    public int getColumn() {
        return column;
    }

    public void setColumn(int column) {
        this.column = column;
    }

    /**
     * 接受访问者
     */
    public abstract <T> T accept(AstVisitor<T> visitor);
}

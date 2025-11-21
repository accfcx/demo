package com.accfcx.dsl.sql.parser.ast;

import java.util.List;

/**
 * 函数调用表达式
 */
public class FunctionExpr extends SqlNode {
    private final String name;
    private final List<SqlNode> arguments;
    private final boolean distinct; // 用于 COUNT(DISTINCT x)

    public FunctionExpr(String name, List<SqlNode> arguments, boolean distinct) {
        this.name = name;
        this.arguments = arguments;
        this.distinct = distinct;
    }

    public FunctionExpr(String name, List<SqlNode> arguments) {
        this(name, arguments, false);
    }

    public String getName() {
        return name;
    }

    public List<SqlNode> getArguments() {
        return arguments;
    }

    public boolean isDistinct() {
        return distinct;
    }

    @Override
    public <T> T accept(SqlVisitor<T> visitor) {
        return visitor.visitFunction(this);
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder(name).append("(");
        if (distinct) sb.append("DISTINCT ");
        for (int i = 0; i < arguments.size(); i++) {
            if (i > 0) sb.append(", ");
            sb.append(arguments.get(i));
        }
        sb.append(")");
        return sb.toString();
    }
}

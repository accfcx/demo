package com.accfcx.dsl.sql.parser.ast;

/**
 * 表名引用
 */
public class TableName extends TableRef {
    private final String name;
    private final String alias;

    public TableName(String name, String alias) {
        this.name = name;
        this.alias = alias;
    }

    public String getName() {
        return name;
    }

    @Override
    public String getAlias() {
        return alias != null ? alias : name;
    }

    @Override
    public String toString() {
        return alias != null ? name + " AS " + alias : name;
    }
}

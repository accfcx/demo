package com.accfcx.dsl.sql.parser;

/**
 * SQL词法单元
 */
public class SqlToken {
    private final SqlTokenType type;
    private final Object value;
    private final int position;

    public SqlToken(SqlTokenType type, Object value, int position) {
        this.type = type;
        this.value = value;
        this.position = position;
    }

    public SqlTokenType getType() {
        return type;
    }

    public Object getValue() {
        return value;
    }

    public int getPosition() {
        return position;
    }

    @Override
    public String toString() {
        return String.format("SqlToken(%s, %s)", type, value);
    }
}

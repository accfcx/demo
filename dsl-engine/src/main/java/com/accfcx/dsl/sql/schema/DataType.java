package com.accfcx.dsl.sql.schema;

/**
 * SQL数据类型
 */
public enum DataType {
    INTEGER,
    LONG,
    DOUBLE,
    STRING,
    BOOLEAN,
    DATE,
    TIMESTAMP,
    ARRAY,
    MAP,
    STRUCT,
    NULL;

    public static DataType fromValue(Object value) {
        if (value == null) return NULL;
        if (value instanceof Integer) return INTEGER;
        if (value instanceof Long) return LONG;
        if (value instanceof Double || value instanceof Float) return DOUBLE;
        if (value instanceof String) return STRING;
        if (value instanceof Boolean) return BOOLEAN;
        if (value instanceof java.util.List) return ARRAY;
        if (value instanceof java.util.Map) return MAP;
        return STRING;
    }

    public boolean isNumeric() {
        return this == INTEGER || this == LONG || this == DOUBLE;
    }
}

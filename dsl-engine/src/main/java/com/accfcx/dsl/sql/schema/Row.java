package com.accfcx.dsl.sql.schema;

import java.util.*;

/**
 * 数据行
 */
public class Row {
    private final Object[] values;
    private final Schema schema;

    public Row(Object[] values, Schema schema) {
        this.values = values;
        this.schema = schema;
    }

    public Row(Object[] values) {
        this.values = values;
        this.schema = null;
    }

    public static Row of(Object... values) {
        return new Row(values);
    }

    public Object get(int index) {
        return values[index];
    }

    public Object get(String columnName) {
        if (schema == null) {
            throw new IllegalStateException("Row has no schema");
        }
        int index = schema.getColumnIndex(columnName);
        if (index < 0) {
            throw new IllegalArgumentException("Column not found: " + columnName);
        }
        return values[index];
    }

    public int getInt(int index) {
        Object v = values[index];
        if (v instanceof Number) return ((Number) v).intValue();
        return Integer.parseInt(String.valueOf(v));
    }

    public long getLong(int index) {
        Object v = values[index];
        if (v instanceof Number) return ((Number) v).longValue();
        return Long.parseLong(String.valueOf(v));
    }

    public double getDouble(int index) {
        Object v = values[index];
        if (v instanceof Number) return ((Number) v).doubleValue();
        return Double.parseDouble(String.valueOf(v));
    }

    public String getString(int index) {
        Object v = values[index];
        return v == null ? null : String.valueOf(v);
    }

    public boolean getBoolean(int index) {
        Object v = values[index];
        if (v instanceof Boolean) return (Boolean) v;
        return Boolean.parseBoolean(String.valueOf(v));
    }

    public int size() {
        return values.length;
    }

    public Object[] getValues() {
        return values;
    }

    public Schema getSchema() {
        return schema;
    }

    public Row withSchema(Schema schema) {
        return new Row(values, schema);
    }

    /**
     * 选择指定列
     */
    public Row select(int... indices) {
        Object[] selected = new Object[indices.length];
        for (int i = 0; i < indices.length; i++) {
            selected[i] = values[indices[i]];
        }
        return new Row(selected);
    }

    /**
     * 合并两行
     */
    public Row merge(Row other) {
        Object[] merged = new Object[values.length + other.values.length];
        System.arraycopy(values, 0, merged, 0, values.length);
        System.arraycopy(other.values, 0, merged, values.length, other.values.length);
        return new Row(merged);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Row row = (Row) o;
        return Arrays.equals(values, row.values);
    }

    @Override
    public int hashCode() {
        return Arrays.hashCode(values);
    }

    @Override
    public String toString() {
        return "Row" + Arrays.toString(values);
    }
}

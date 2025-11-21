package com.accfcx.dsl.sql.schema;

import java.util.*;

/**
 * 表结构定义
 */
public class Schema {
    private final List<Column> columns;
    private final Map<String, Integer> nameToIndex;

    public Schema(List<Column> columns) {
        this.columns = new ArrayList<>(columns);
        this.nameToIndex = new HashMap<>();
        for (int i = 0; i < columns.size(); i++) {
            nameToIndex.put(columns.get(i).getName().toLowerCase(), i);
        }
    }

    public static Schema of(Column... columns) {
        return new Schema(Arrays.asList(columns));
    }

    public static Schema of(String... columnNames) {
        List<Column> columns = new ArrayList<>();
        for (String name : columnNames) {
            columns.add(new Column(name, DataType.STRING));
        }
        return new Schema(columns);
    }

    public List<Column> getColumns() {
        return Collections.unmodifiableList(columns);
    }

    public int getColumnCount() {
        return columns.size();
    }

    public Column getColumn(int index) {
        return columns.get(index);
    }

    public Column getColumn(String name) {
        Integer index = nameToIndex.get(name.toLowerCase());
        if (index == null) {
            throw new IllegalArgumentException("Column not found: " + name);
        }
        return columns.get(index);
    }

    public int getColumnIndex(String name) {
        Integer index = nameToIndex.get(name.toLowerCase());
        if (index == null) {
            return -1;
        }
        return index;
    }

    public boolean hasColumn(String name) {
        return nameToIndex.containsKey(name.toLowerCase());
    }

    public Schema select(String... columnNames) {
        List<Column> selected = new ArrayList<>();
        for (String name : columnNames) {
            selected.add(getColumn(name));
        }
        return new Schema(selected);
    }

    public Schema merge(Schema other) {
        List<Column> merged = new ArrayList<>(columns);
        merged.addAll(other.columns);
        return new Schema(merged);
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder("Schema(");
        for (int i = 0; i < columns.size(); i++) {
            if (i > 0) sb.append(", ");
            sb.append(columns.get(i));
        }
        sb.append(")");
        return sb.toString();
    }
}

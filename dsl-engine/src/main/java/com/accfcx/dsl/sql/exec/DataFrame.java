package com.accfcx.dsl.sql.exec;

import com.accfcx.dsl.sql.rel.RelIterator;
import com.accfcx.dsl.sql.rel.RelNode;
import com.accfcx.dsl.sql.schema.Row;
import com.accfcx.dsl.sql.schema.Schema;

import java.util.ArrayList;
import java.util.List;

/**
 * DataFrame - 类似Spark的DataFrame API
 * Provides a DataFrame-like interface for query results
 */
public class DataFrame {
    private final RelNode relNode;

    public DataFrame(RelNode relNode) {
        this.relNode = relNode;
    }

    public Schema getSchema() {
        return relNode.getSchema();
    }

    /**
     * 收集所有结果
     */
    public List<Row> collect() {
        List<Row> rows = new ArrayList<>();
        RelIterator iter = relNode.iterator();
        while (iter.hasNext()) {
            rows.add(iter.next());
        }
        return rows;
    }

    /**
     * 获取第一行
     */
    public Row first() {
        RelIterator iter = relNode.iterator();
        return iter.hasNext() ? iter.next() : null;
    }

    /**
     * 获取前N行
     */
    public List<Row> take(int n) {
        List<Row> rows = new ArrayList<>();
        RelIterator iter = relNode.iterator();
        int count = 0;
        while (iter.hasNext() && count < n) {
            rows.add(iter.next());
            count++;
        }
        return rows;
    }

    /**
     * 统计行数
     */
    public long count() {
        long count = 0;
        RelIterator iter = relNode.iterator();
        while (iter.hasNext()) {
            iter.next();
            count++;
        }
        return count;
    }

    /**
     * 打印Schema
     */
    public void printSchema() {
        System.out.println("root");
        for (var col : getSchema().getColumns()) {
            System.out.println(" |-- " + col.getName() + ": " + col.getType() +
                             (col.isNullable() ? " (nullable)" : ""));
        }
    }

    /**
     * 显示数据 (类似Spark的show)
     */
    public void show() {
        show(20);
    }

    public void show(int numRows) {
        List<Row> rows = take(numRows);
        Schema schema = getSchema();

        // 计算列宽
        int[] widths = new int[schema.getColumnCount()];
        for (int i = 0; i < schema.getColumnCount(); i++) {
            widths[i] = schema.getColumn(i).getName().length();
        }
        for (Row row : rows) {
            for (int i = 0; i < row.size(); i++) {
                Object val = row.get(i);
                int len = val == null ? 4 : val.toString().length();
                widths[i] = Math.max(widths[i], len);
            }
        }

        // 打印分隔线
        StringBuilder separator = new StringBuilder("+");
        for (int width : widths) {
            separator.append("-".repeat(width + 2)).append("+");
        }
        System.out.println(separator);

        // 打印表头
        StringBuilder header = new StringBuilder("|");
        for (int i = 0; i < schema.getColumnCount(); i++) {
            header.append(" ").append(pad(schema.getColumn(i).getName(), widths[i])).append(" |");
        }
        System.out.println(header);
        System.out.println(separator);

        // 打印数据
        for (Row row : rows) {
            StringBuilder line = new StringBuilder("|");
            for (int i = 0; i < row.size(); i++) {
                Object val = row.get(i);
                String str = val == null ? "null" : val.toString();
                line.append(" ").append(pad(str, widths[i])).append(" |");
            }
            System.out.println(line);
        }
        System.out.println(separator);

        // 显示总行数
        if (rows.size() == numRows) {
            System.out.println("showing top " + numRows + " rows");
        }
    }

    private String pad(String s, int width) {
        if (s.length() >= width) return s;
        return s + " ".repeat(width - s.length());
    }

    /**
     * 获取执行计划
     */
    public String explain() {
        return relNode.explain();
    }

    /**
     * 转换为二维数组
     */
    public Object[][] toArray() {
        List<Row> rows = collect();
        Object[][] result = new Object[rows.size()][];
        for (int i = 0; i < rows.size(); i++) {
            result[i] = rows.get(i).getValues();
        }
        return result;
    }
}

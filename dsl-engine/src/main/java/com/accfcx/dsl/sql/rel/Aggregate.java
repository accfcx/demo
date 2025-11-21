package com.accfcx.dsl.sql.rel;

import com.accfcx.dsl.sql.exec.ExpressionEvaluator;
import com.accfcx.dsl.sql.parser.ast.*;
import com.accfcx.dsl.sql.schema.Column;
import com.accfcx.dsl.sql.schema.DataType;
import com.accfcx.dsl.sql.schema.Row;
import com.accfcx.dsl.sql.schema.Schema;

import java.util.*;

/**
 * 聚合操作 (GROUP BY + 聚合函数)
 * Aggregate operator - performs grouping and aggregation
 */
public class Aggregate extends RelNode {
    private final RelNode input;
    private final List<SqlNode> groupByExprs;
    private final List<SqlNode> aggregateExprs;
    private final List<String> aliases;
    private final Schema outputSchema;
    private final ExpressionEvaluator evaluator;

    public Aggregate(RelNode input, List<SqlNode> groupByExprs,
                     List<SqlNode> aggregateExprs, List<String> aliases) {
        this.input = input;
        this.groupByExprs = groupByExprs;
        this.aggregateExprs = aggregateExprs;
        this.aliases = aliases;
        this.evaluator = new ExpressionEvaluator(input.getSchema());
        this.outputSchema = computeSchema();
    }

    private Schema computeSchema() {
        List<Column> columns = new ArrayList<>();

        // Group by columns
        for (SqlNode expr : groupByExprs) {
            String name = inferColumnName(expr);
            columns.add(new Column(name, DataType.STRING));
        }

        // Aggregate columns
        for (int i = 0; i < aggregateExprs.size(); i++) {
            String name = aliases.get(i);
            if (name == null) {
                name = inferColumnName(aggregateExprs.get(i));
            }
            columns.add(new Column(name, DataType.DOUBLE));
        }

        return new Schema(columns);
    }

    private String inferColumnName(SqlNode expr) {
        if (expr instanceof ColumnExpr) {
            return ((ColumnExpr) expr).getColumn();
        }
        if (expr instanceof FunctionExpr) {
            return ((FunctionExpr) expr).getName().toLowerCase();
        }
        return "expr";
    }

    @Override
    public Schema getSchema() {
        return outputSchema;
    }

    @Override
    public RelIterator iterator() {
        return new AggregateIterator();
    }

    @Override
    public String explain() {
        StringBuilder sb = new StringBuilder("Aggregate(");
        sb.append("groupBy=[");
        for (int i = 0; i < groupByExprs.size(); i++) {
            if (i > 0) sb.append(", ");
            sb.append(groupByExprs.get(i));
        }
        sb.append("], aggs=[");
        for (int i = 0; i < aggregateExprs.size(); i++) {
            if (i > 0) sb.append(", ");
            sb.append(aggregateExprs.get(i));
        }
        sb.append("])\n  ").append(input.explain().replace("\n", "\n  "));
        return sb.toString();
    }

    private class AggregateIterator implements RelIterator {
        private List<Row> results;
        private int index;

        public AggregateIterator() {
            reset();
        }

        @Override
        public boolean hasNext() {
            return index < results.size();
        }

        @Override
        public Row next() {
            return results.get(index++);
        }

        @Override
        public void reset() {
            results = computeAggregates();
            index = 0;
        }

        private List<Row> computeAggregates() {
            // 收集所有行并分组
            Map<List<Object>, List<Row>> groups = new LinkedHashMap<>();

            RelIterator iter = input.iterator();
            while (iter.hasNext()) {
                Row row = iter.next();
                List<Object> key = computeGroupKey(row);
                groups.computeIfAbsent(key, k -> new ArrayList<>()).add(row);
            }

            // 如果没有group by，整个结果集作为一个组
            if (groupByExprs.isEmpty() && groups.isEmpty()) {
                groups.put(Collections.emptyList(), new ArrayList<>());
            }

            // 计算每个组的聚合值
            List<Row> results = new ArrayList<>();
            for (Map.Entry<List<Object>, List<Row>> entry : groups.entrySet()) {
                List<Object> key = entry.getKey();
                List<Row> rows = entry.getValue();

                Object[] values = new Object[key.size() + aggregateExprs.size()];

                // Group by values
                for (int i = 0; i < key.size(); i++) {
                    values[i] = key.get(i);
                }

                // Aggregate values
                for (int i = 0; i < aggregateExprs.size(); i++) {
                    values[key.size() + i] = computeAggregate(aggregateExprs.get(i), rows);
                }

                results.add(new Row(values, outputSchema));
            }

            return results;
        }

        private List<Object> computeGroupKey(Row row) {
            List<Object> key = new ArrayList<>();
            for (SqlNode expr : groupByExprs) {
                key.add(evaluator.evaluate(expr, row));
            }
            return key;
        }

        private Object computeAggregate(SqlNode expr, List<Row> rows) {
            if (!(expr instanceof FunctionExpr)) {
                // 非聚合函数，返回第一行的值
                return rows.isEmpty() ? null : evaluator.evaluate(expr, rows.get(0));
            }

            FunctionExpr func = (FunctionExpr) expr;
            String name = func.getName().toUpperCase();
            List<SqlNode> args = func.getArguments();

            switch (name) {
                case "COUNT":
                    if (args.isEmpty() || args.get(0) instanceof StarExpr) {
                        return (long) rows.size();
                    }
                    return rows.stream()
                        .map(r -> evaluator.evaluate(args.get(0), r))
                        .filter(Objects::nonNull)
                        .count();

                case "SUM":
                    return rows.stream()
                        .map(r -> evaluator.evaluate(args.get(0), r))
                        .filter(Objects::nonNull)
                        .mapToDouble(this::toDouble)
                        .sum();

                case "AVG":
                    return rows.stream()
                        .map(r -> evaluator.evaluate(args.get(0), r))
                        .filter(Objects::nonNull)
                        .mapToDouble(this::toDouble)
                        .average()
                        .orElse(0.0);

                case "MIN":
                    return rows.stream()
                        .map(r -> evaluator.evaluate(args.get(0), r))
                        .filter(Objects::nonNull)
                        .min(this::compare)
                        .orElse(null);

                case "MAX":
                    return rows.stream()
                        .map(r -> evaluator.evaluate(args.get(0), r))
                        .filter(Objects::nonNull)
                        .max(this::compare)
                        .orElse(null);

                default:
                    throw new UnsupportedOperationException("Unknown aggregate function: " + name);
            }
        }

        private double toDouble(Object obj) {
            if (obj instanceof Number) return ((Number) obj).doubleValue();
            return Double.parseDouble(obj.toString());
        }

        @SuppressWarnings("unchecked")
        private int compare(Object a, Object b) {
            if (a instanceof Comparable && b instanceof Comparable) {
                return ((Comparable<Object>) a).compareTo(b);
            }
            return a.toString().compareTo(b.toString());
        }
    }
}

package com.accfcx.dsl.sql.rel;

import com.accfcx.dsl.sql.exec.ExpressionEvaluator;
import com.accfcx.dsl.sql.parser.ast.*;
import com.accfcx.dsl.sql.schema.Column;
import com.accfcx.dsl.sql.schema.DataType;
import com.accfcx.dsl.sql.schema.Row;
import com.accfcx.dsl.sql.schema.Schema;

import java.util.ArrayList;
import java.util.List;

/**
 * 投影操作 (SELECT columns)
 * Project operator - selects specific columns/expressions
 */
public class Project extends RelNode {
    private final RelNode input;
    private final List<SqlNode> expressions;
    private final List<String> aliases;
    private final Schema outputSchema;
    private final ExpressionEvaluator evaluator;

    public Project(RelNode input, List<SqlNode> expressions, List<String> aliases) {
        this.input = input;
        this.expressions = expressions;
        this.aliases = aliases;
        this.evaluator = new ExpressionEvaluator(input.getSchema());
        this.outputSchema = computeSchema();
    }

    private Schema computeSchema() {
        List<Column> columns = new ArrayList<>();
        for (int i = 0; i < expressions.size(); i++) {
            SqlNode expr = expressions.get(i);
            String name = aliases.get(i);
            if (name == null) {
                name = inferColumnName(expr);
            }
            DataType type = inferType(expr);
            columns.add(new Column(name, type));
        }
        return new Schema(columns);
    }

    private String inferColumnName(SqlNode expr) {
        if (expr instanceof ColumnExpr) {
            return ((ColumnExpr) expr).getColumn();
        }
        if (expr instanceof AliasExpr) {
            return ((AliasExpr) expr).getAlias();
        }
        if (expr instanceof FunctionExpr) {
            return ((FunctionExpr) expr).getName();
        }
        return "expr_" + expressions.indexOf(expr);
    }

    private DataType inferType(SqlNode expr) {
        if (expr instanceof LiteralExpr) {
            return DataType.fromValue(((LiteralExpr) expr).getValue());
        }
        if (expr instanceof ColumnExpr) {
            ColumnExpr col = (ColumnExpr) expr;
            Schema inputSchema = input.getSchema();
            if (inputSchema.hasColumn(col.getColumn())) {
                return inputSchema.getColumn(col.getColumn()).getType();
            }
        }
        return DataType.STRING;
    }

    @Override
    public Schema getSchema() {
        return outputSchema;
    }

    @Override
    public RelIterator iterator() {
        return new ProjectIterator();
    }

    @Override
    public String explain() {
        StringBuilder sb = new StringBuilder("Project(");
        for (int i = 0; i < expressions.size(); i++) {
            if (i > 0) sb.append(", ");
            sb.append(expressions.get(i));
            if (aliases.get(i) != null) {
                sb.append(" AS ").append(aliases.get(i));
            }
        }
        sb.append(")\n  ").append(input.explain().replace("\n", "\n  "));
        return sb.toString();
    }

    private class ProjectIterator implements RelIterator {
        private RelIterator inputIter;

        public ProjectIterator() {
            reset();
        }

        @Override
        public boolean hasNext() {
            return inputIter.hasNext();
        }

        @Override
        public Row next() {
            Row inputRow = inputIter.next();
            Object[] values = new Object[expressions.size()];
            for (int i = 0; i < expressions.size(); i++) {
                values[i] = evaluator.evaluate(expressions.get(i), inputRow);
            }
            return new Row(values, outputSchema);
        }

        @Override
        public void reset() {
            inputIter = input.iterator();
        }
    }
}

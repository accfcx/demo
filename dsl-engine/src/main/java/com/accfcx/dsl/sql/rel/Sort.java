package com.accfcx.dsl.sql.rel;

import com.accfcx.dsl.sql.exec.ExpressionEvaluator;
import com.accfcx.dsl.sql.parser.ast.SqlNode;
import com.accfcx.dsl.sql.schema.Row;
import com.accfcx.dsl.sql.schema.Schema;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * 排序操作 (ORDER BY)
 * Sort operator - orders rows based on expressions
 */
public class Sort extends RelNode {
    private final RelNode input;
    private final List<SqlNode> orderByExprs;
    private final List<Boolean> ascendings;
    private final ExpressionEvaluator evaluator;

    public Sort(RelNode input, List<SqlNode> orderByExprs, List<Boolean> ascendings) {
        this.input = input;
        this.orderByExprs = orderByExprs;
        this.ascendings = ascendings;
        this.evaluator = new ExpressionEvaluator(input.getSchema());
    }

    @Override
    public Schema getSchema() {
        return input.getSchema();
    }

    @Override
    public RelIterator iterator() {
        return new SortIterator();
    }

    @Override
    public String explain() {
        StringBuilder sb = new StringBuilder("Sort(");
        for (int i = 0; i < orderByExprs.size(); i++) {
            if (i > 0) sb.append(", ");
            sb.append(orderByExprs.get(i));
            sb.append(ascendings.get(i) ? " ASC" : " DESC");
        }
        sb.append(")\n  ").append(input.explain().replace("\n", "\n  "));
        return sb.toString();
    }

    private class SortIterator implements RelIterator {
        private List<Row> sortedRows;
        private int index;

        public SortIterator() {
            reset();
        }

        @Override
        public boolean hasNext() {
            return index < sortedRows.size();
        }

        @Override
        public Row next() {
            return sortedRows.get(index++);
        }

        @Override
        public void reset() {
            sortedRows = collectAndSort();
            index = 0;
        }

        private List<Row> collectAndSort() {
            List<Row> rows = new ArrayList<>();
            RelIterator iter = input.iterator();
            while (iter.hasNext()) {
                rows.add(iter.next());
            }

            rows.sort(createComparator());
            return rows;
        }

        @SuppressWarnings("unchecked")
        private Comparator<Row> createComparator() {
            return (row1, row2) -> {
                for (int i = 0; i < orderByExprs.size(); i++) {
                    Object val1 = evaluator.evaluate(orderByExprs.get(i), row1);
                    Object val2 = evaluator.evaluate(orderByExprs.get(i), row2);

                    int cmp;
                    if (val1 == null && val2 == null) {
                        cmp = 0;
                    } else if (val1 == null) {
                        cmp = 1;
                    } else if (val2 == null) {
                        cmp = -1;
                    } else if (val1 instanceof Comparable) {
                        cmp = ((Comparable<Object>) val1).compareTo(val2);
                    } else {
                        cmp = val1.toString().compareTo(val2.toString());
                    }

                    if (!ascendings.get(i)) {
                        cmp = -cmp;
                    }

                    if (cmp != 0) return cmp;
                }
                return 0;
            };
        }
    }
}

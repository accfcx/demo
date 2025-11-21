package com.accfcx.dsl.sql.rel;

import com.accfcx.dsl.sql.exec.ExpressionEvaluator;
import com.accfcx.dsl.sql.parser.ast.SqlNode;
import com.accfcx.dsl.sql.schema.Row;
import com.accfcx.dsl.sql.schema.Schema;

/**
 * 过滤操作 (WHERE)
 * Filter operator - filters rows based on a predicate
 */
public class Filter extends RelNode {
    private final RelNode input;
    private final SqlNode predicate;
    private final ExpressionEvaluator evaluator;

    public Filter(RelNode input, SqlNode predicate) {
        this.input = input;
        this.predicate = predicate;
        this.evaluator = new ExpressionEvaluator(input.getSchema());
    }

    @Override
    public Schema getSchema() {
        return input.getSchema();
    }

    public SqlNode getPredicate() {
        return predicate;
    }

    @Override
    public RelIterator iterator() {
        return new FilterIterator();
    }

    @Override
    public String explain() {
        return "Filter(" + predicate + ")\n  " + input.explain().replace("\n", "\n  ");
    }

    private class FilterIterator implements RelIterator {
        private RelIterator inputIter;
        private Row nextRow;

        public FilterIterator() {
            reset();
        }

        @Override
        public boolean hasNext() {
            while (nextRow == null && inputIter.hasNext()) {
                Row row = inputIter.next();
                Object result = evaluator.evaluate(predicate, row);
                if (result instanceof Boolean && (Boolean) result) {
                    nextRow = row;
                    return true;
                }
            }
            return nextRow != null;
        }

        @Override
        public Row next() {
            if (nextRow == null && !hasNext()) {
                throw new IllegalStateException("No more rows");
            }
            Row result = nextRow;
            nextRow = null;
            return result;
        }

        @Override
        public void reset() {
            inputIter = input.iterator();
            nextRow = null;
        }
    }
}

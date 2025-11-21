package com.accfcx.dsl.sql.rel;

import com.accfcx.dsl.sql.schema.Row;
import com.accfcx.dsl.sql.schema.Schema;

/**
 * 限制操作 (LIMIT/OFFSET)
 * Limit operator - limits the number of rows
 */
public class Limit extends RelNode {
    private final RelNode input;
    private final int limit;
    private final int offset;

    public Limit(RelNode input, int limit, int offset) {
        this.input = input;
        this.limit = limit;
        this.offset = offset;
    }

    @Override
    public Schema getSchema() {
        return input.getSchema();
    }

    @Override
    public RelIterator iterator() {
        return new LimitIterator();
    }

    @Override
    public String explain() {
        String desc = "Limit(" + limit;
        if (offset > 0) {
            desc += ", offset=" + offset;
        }
        desc += ")\n  " + input.explain().replace("\n", "\n  ");
        return desc;
    }

    private class LimitIterator implements RelIterator {
        private RelIterator inputIter;
        private int count;
        private int skipped;

        public LimitIterator() {
            reset();
        }

        @Override
        public boolean hasNext() {
            // Skip offset rows
            while (skipped < offset && inputIter.hasNext()) {
                inputIter.next();
                skipped++;
            }
            return count < limit && inputIter.hasNext();
        }

        @Override
        public Row next() {
            if (!hasNext()) {
                throw new IllegalStateException("No more rows");
            }
            count++;
            return inputIter.next();
        }

        @Override
        public void reset() {
            inputIter = input.iterator();
            count = 0;
            skipped = 0;
        }
    }
}

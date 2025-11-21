package com.accfcx.dsl.sql.rel;

import com.accfcx.dsl.sql.schema.Row;
import com.accfcx.dsl.sql.schema.Schema;

import java.util.*;

/**
 * 去重操作 (DISTINCT)
 * Distinct operator - removes duplicate rows
 */
public class Distinct extends RelNode {
    private final RelNode input;

    public Distinct(RelNode input) {
        this.input = input;
    }

    @Override
    public Schema getSchema() {
        return input.getSchema();
    }

    @Override
    public RelIterator iterator() {
        return new DistinctIterator();
    }

    @Override
    public String explain() {
        return "Distinct\n  " + input.explain().replace("\n", "\n  ");
    }

    private class DistinctIterator implements RelIterator {
        private List<Row> distinctRows;
        private int index;

        public DistinctIterator() {
            reset();
        }

        @Override
        public boolean hasNext() {
            return index < distinctRows.size();
        }

        @Override
        public Row next() {
            return distinctRows.get(index++);
        }

        @Override
        public void reset() {
            Set<List<Object>> seen = new LinkedHashSet<>();
            distinctRows = new ArrayList<>();

            RelIterator iter = input.iterator();
            while (iter.hasNext()) {
                Row row = iter.next();
                List<Object> key = Arrays.asList(row.getValues());
                if (seen.add(key)) {
                    distinctRows.add(row);
                }
            }
            index = 0;
        }
    }
}

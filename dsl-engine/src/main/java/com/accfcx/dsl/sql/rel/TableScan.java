package com.accfcx.dsl.sql.rel;

import com.accfcx.dsl.sql.schema.Row;
import com.accfcx.dsl.sql.schema.Schema;

import java.util.Iterator;
import java.util.List;

/**
 * 表扫描操作
 * Table scan operator - reads all rows from a table
 */
public class TableScan extends RelNode {
    private final String tableName;
    private final Schema schema;
    private final List<Row> data;

    public TableScan(String tableName, Schema schema, List<Row> data) {
        this.tableName = tableName;
        this.schema = schema;
        this.data = data;
    }

    public String getTableName() {
        return tableName;
    }

    @Override
    public Schema getSchema() {
        return schema;
    }

    public List<Row> getData() {
        return data;
    }

    @Override
    public RelIterator iterator() {
        return new TableScanIterator();
    }

    @Override
    public String explain() {
        return "TableScan(" + tableName + ")";
    }

    private class TableScanIterator implements RelIterator {
        private Iterator<Row> iter;

        public TableScanIterator() {
            reset();
        }

        @Override
        public boolean hasNext() {
            return iter.hasNext();
        }

        @Override
        public Row next() {
            return iter.next().withSchema(schema);
        }

        @Override
        public void reset() {
            iter = data.iterator();
        }
    }
}

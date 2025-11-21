package com.accfcx.dsl.sql.exec;

import com.accfcx.dsl.sql.parser.SqlParser;
import com.accfcx.dsl.sql.parser.ast.*;
import com.accfcx.dsl.sql.rel.*;
import com.accfcx.dsl.sql.schema.Column;
import com.accfcx.dsl.sql.schema.DataType;
import com.accfcx.dsl.sql.schema.Row;
import com.accfcx.dsl.sql.schema.Schema;

import java.util.*;

/**
 * SQL执行器
 * Main SQL execution engine
 */
public class SqlExecutor {
    private final Map<String, TableData> tables = new HashMap<>();

    /**
     * 注册表
     */
    public SqlExecutor registerTable(String name, Schema schema, List<Row> data) {
        tables.put(name.toLowerCase(), new TableData(schema, data));
        return this;
    }

    /**
     * 注册表 (从二维数组)
     */
    public SqlExecutor registerTable(String name, String[] columns, Object[][] data) {
        // 推断schema
        List<Column> cols = new ArrayList<>();
        for (String colName : columns) {
            cols.add(new Column(colName, DataType.STRING));
        }
        Schema schema = new Schema(cols);

        // 转换数据
        List<Row> rows = new ArrayList<>();
        for (Object[] rowData : data) {
            rows.add(new Row(rowData, schema));
        }

        return registerTable(name, schema, rows);
    }

    /**
     * 执行SQL
     */
    public DataFrame execute(String sql) {
        SelectStmt stmt = SqlParser.parse(sql);
        RelNode plan = buildPlan(stmt);
        return new DataFrame(plan);
    }

    /**
     * 构建执行计划
     */
    private RelNode buildPlan(SelectStmt stmt) {
        RelNode node;

        // FROM
        if (stmt.getFrom() != null) {
            node = buildTableRef(stmt.getFrom());
        } else {
            // 无FROM子句,创建单行虚拟表
            node = new TableScan("dual", Schema.of("dummy"),
                Collections.singletonList(Row.of(1)));
        }

        // WHERE
        if (stmt.getWhere() != null) {
            node = new Filter(node, stmt.getWhere());
        }

        // GROUP BY / Aggregation
        List<SqlNode> selectItems = stmt.getSelectItems();
        List<SqlNode> groupByExprs = stmt.getGroupBy() != null ?
            stmt.getGroupBy() : Collections.emptyList();

        if (!groupByExprs.isEmpty() || hasAggregation(selectItems)) {
            // 分离聚合和非聚合表达式
            List<SqlNode> aggExprs = new ArrayList<>();
            List<String> aggAliases = new ArrayList<>();

            for (SqlNode item : selectItems) {
                SqlNode expr = item;
                String alias = null;
                if (item instanceof AliasExpr) {
                    alias = ((AliasExpr) item).getAlias();
                    expr = ((AliasExpr) item).getExpression();
                }
                if (isAggregate(expr) || !groupByExprs.isEmpty()) {
                    aggExprs.add(expr);
                    aggAliases.add(alias);
                }
            }

            node = new Aggregate(node, groupByExprs, aggExprs, aggAliases);

            // HAVING
            if (stmt.getHaving() != null) {
                node = new Filter(node, stmt.getHaving());
            }
        } else {
            // 简单投影
            List<SqlNode> projectExprs = new ArrayList<>();
            List<String> aliases = new ArrayList<>();

            for (SqlNode item : selectItems) {
                if (item instanceof StarExpr) {
                    // 展开 *
                    StarExpr star = (StarExpr) item;
                    for (Column col : node.getSchema().getColumns()) {
                        if (star.getTable() == null ||
                            col.getName().toLowerCase().startsWith(star.getTable().toLowerCase() + ".")) {
                            projectExprs.add(new ColumnExpr(col.getName()));
                            aliases.add(col.getName());
                        }
                    }
                } else if (item instanceof AliasExpr) {
                    projectExprs.add(((AliasExpr) item).getExpression());
                    aliases.add(((AliasExpr) item).getAlias());
                } else {
                    projectExprs.add(item);
                    aliases.add(null);
                }
            }

            if (!projectExprs.isEmpty()) {
                node = new Project(node, projectExprs, aliases);
            }
        }

        // DISTINCT
        if (stmt.isDistinct()) {
            node = new Distinct(node);
        }

        // ORDER BY
        if (stmt.getOrderBy() != null && !stmt.getOrderBy().isEmpty()) {
            List<SqlNode> orderExprs = new ArrayList<>();
            List<Boolean> ascendings = new ArrayList<>();
            for (SelectStmt.OrderItem item : stmt.getOrderBy()) {
                orderExprs.add(item.getExpression());
                ascendings.add(item.isAscending());
            }
            node = new Sort(node, orderExprs, ascendings);
        }

        // LIMIT
        if (stmt.getLimit() != null) {
            int offset = stmt.getOffset() != null ? stmt.getOffset() : 0;
            node = new Limit(node, stmt.getLimit(), offset);
        }

        return node;
    }

    private RelNode buildTableRef(TableRef ref) {
        if (ref instanceof TableName) {
            TableName tableName = (TableName) ref;
            String name = tableName.getName().toLowerCase();
            TableData tableData = tables.get(name);
            if (tableData == null) {
                throw new RuntimeException("Table not found: " + tableName.getName());
            }

            // 如果有别名,需要重命名列
            Schema schema = tableData.schema;
            if (tableName.getAlias() != null && !tableName.getAlias().equals(tableName.getName())) {
                List<Column> renamedCols = new ArrayList<>();
                for (Column col : schema.getColumns()) {
                    renamedCols.add(new Column(tableName.getAlias() + "." + col.getName(),
                                              col.getType(), col.isNullable()));
                }
                schema = new Schema(renamedCols);
            }

            return new TableScan(tableName.getAlias(), schema, tableData.data);
        }

        if (ref instanceof JoinRef) {
            JoinRef joinRef = (JoinRef) ref;
            RelNode left = buildTableRef(joinRef.getLeft());
            RelNode right = buildTableRef(joinRef.getRight());

            Join.JoinType joinType;
            switch (joinRef.getJoinType()) {
                case LEFT: joinType = Join.JoinType.LEFT; break;
                case RIGHT: joinType = Join.JoinType.RIGHT; break;
                case FULL: joinType = Join.JoinType.FULL; break;
                case CROSS: joinType = Join.JoinType.CROSS; break;
                default: joinType = Join.JoinType.INNER; break;
            }

            return new Join(left, right, joinType, joinRef.getCondition());
        }

        if (ref instanceof SubqueryRef) {
            SubqueryRef subRef = (SubqueryRef) ref;
            return buildPlan(subRef.getSubquery());
        }

        throw new UnsupportedOperationException("Unknown table ref type: " + ref.getClass());
    }

    private boolean hasAggregation(List<SqlNode> items) {
        for (SqlNode item : items) {
            if (containsAggregate(item)) {
                return true;
            }
        }
        return false;
    }

    private boolean containsAggregate(SqlNode node) {
        if (isAggregate(node)) return true;
        if (node instanceof AliasExpr) {
            return containsAggregate(((AliasExpr) node).getExpression());
        }
        if (node instanceof BinaryExpr) {
            BinaryExpr bin = (BinaryExpr) node;
            return containsAggregate(bin.getLeft()) || containsAggregate(bin.getRight());
        }
        return false;
    }

    private boolean isAggregate(SqlNode node) {
        if (node instanceof FunctionExpr) {
            String name = ((FunctionExpr) node).getName().toUpperCase();
            return name.equals("COUNT") || name.equals("SUM") ||
                   name.equals("AVG") || name.equals("MIN") || name.equals("MAX");
        }
        return false;
    }

    private static class TableData {
        final Schema schema;
        final List<Row> data;

        TableData(Schema schema, List<Row> data) {
            this.schema = schema;
            this.data = data;
        }
    }
}

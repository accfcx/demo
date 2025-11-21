package com.accfcx.dsl.sql.parser.ast;

import java.util.List;

/**
 * SELECT语句
 */
public class SelectStmt extends SqlNode {
    private final boolean distinct;
    private final List<SqlNode> selectItems;
    private final TableRef from;
    private final SqlNode where;
    private final List<SqlNode> groupBy;
    private final SqlNode having;
    private final List<OrderItem> orderBy;
    private final Integer limit;
    private final Integer offset;

    public SelectStmt(boolean distinct, List<SqlNode> selectItems, TableRef from,
                      SqlNode where, List<SqlNode> groupBy, SqlNode having,
                      List<OrderItem> orderBy, Integer limit, Integer offset) {
        this.distinct = distinct;
        this.selectItems = selectItems;
        this.from = from;
        this.where = where;
        this.groupBy = groupBy;
        this.having = having;
        this.orderBy = orderBy;
        this.limit = limit;
        this.offset = offset;
    }

    public boolean isDistinct() {
        return distinct;
    }

    public List<SqlNode> getSelectItems() {
        return selectItems;
    }

    public TableRef getFrom() {
        return from;
    }

    public SqlNode getWhere() {
        return where;
    }

    public List<SqlNode> getGroupBy() {
        return groupBy;
    }

    public SqlNode getHaving() {
        return having;
    }

    public List<OrderItem> getOrderBy() {
        return orderBy;
    }

    public Integer getLimit() {
        return limit;
    }

    public Integer getOffset() {
        return offset;
    }

    @Override
    public <T> T accept(SqlVisitor<T> visitor) {
        return visitor.visitSelect(this);
    }

    /**
     * 排序项
     */
    public static class OrderItem {
        private final SqlNode expression;
        private final boolean ascending;

        public OrderItem(SqlNode expression, boolean ascending) {
            this.expression = expression;
            this.ascending = ascending;
        }

        public SqlNode getExpression() {
            return expression;
        }

        public boolean isAscending() {
            return ascending;
        }
    }
}

package com.accfcx.dsl.sql.parser.ast;

import java.util.List;

/**
 * CASE表达式
 */
public class CaseExpr extends SqlNode {
    private final List<WhenClause> whenClauses;
    private final SqlNode elseExpr;

    public CaseExpr(List<WhenClause> whenClauses, SqlNode elseExpr) {
        this.whenClauses = whenClauses;
        this.elseExpr = elseExpr;
    }

    public List<WhenClause> getWhenClauses() {
        return whenClauses;
    }

    public SqlNode getElseExpr() {
        return elseExpr;
    }

    @Override
    public <T> T accept(SqlVisitor<T> visitor) {
        return visitor.visitCase(this);
    }

    public static class WhenClause {
        private final SqlNode condition;
        private final SqlNode result;

        public WhenClause(SqlNode condition, SqlNode result) {
            this.condition = condition;
            this.result = result;
        }

        public SqlNode getCondition() {
            return condition;
        }

        public SqlNode getResult() {
            return result;
        }
    }
}

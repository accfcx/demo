package com.accfcx.dsl.sql.parser;

import com.accfcx.dsl.sql.parser.ast.*;

import java.util.*;

/**
 * SQL解析器
 * 支持: SELECT, FROM, WHERE, JOIN, GROUP BY, HAVING, ORDER BY, LIMIT
 */
public class SqlParser {
    private final List<SqlToken> tokens;
    private int current = 0;

    public SqlParser(List<SqlToken> tokens) {
        this.tokens = tokens;
    }

    public static SelectStmt parse(String sql) {
        SqlLexer lexer = new SqlLexer(sql);
        List<SqlToken> tokens = lexer.tokenize();
        SqlParser parser = new SqlParser(tokens);
        return parser.parseSelect();
    }

    public SelectStmt parseSelect() {
        consume(SqlTokenType.SELECT, "Expected SELECT");

        // DISTINCT
        boolean distinct = match(SqlTokenType.DISTINCT);
        if (!distinct) match(SqlTokenType.ALL); // 可选的ALL

        // SELECT items
        List<SqlNode> selectItems = parseSelectItems();

        // FROM
        TableRef from = null;
        if (match(SqlTokenType.FROM)) {
            from = parseTableRef();
        }

        // WHERE
        SqlNode where = null;
        if (match(SqlTokenType.WHERE)) {
            where = parseExpression();
        }

        // GROUP BY
        List<SqlNode> groupBy = null;
        if (match(SqlTokenType.GROUP)) {
            consume(SqlTokenType.BY, "Expected BY after GROUP");
            groupBy = parseExpressionList();
        }

        // HAVING
        SqlNode having = null;
        if (match(SqlTokenType.HAVING)) {
            having = parseExpression();
        }

        // ORDER BY
        List<SelectStmt.OrderItem> orderBy = null;
        if (match(SqlTokenType.ORDER)) {
            consume(SqlTokenType.BY, "Expected BY after ORDER");
            orderBy = parseOrderBy();
        }

        // LIMIT
        Integer limit = null;
        Integer offset = null;
        if (match(SqlTokenType.LIMIT)) {
            limit = ((Number) consume(SqlTokenType.NUMBER, "Expected number after LIMIT").getValue()).intValue();
            if (match(SqlTokenType.OFFSET)) {
                offset = ((Number) consume(SqlTokenType.NUMBER, "Expected number after OFFSET").getValue()).intValue();
            }
        }

        return new SelectStmt(distinct, selectItems, from, where, groupBy, having, orderBy, limit, offset);
    }

    private List<SqlNode> parseSelectItems() {
        List<SqlNode> items = new ArrayList<>();
        do {
            items.add(parseSelectItem());
        } while (match(SqlTokenType.COMMA));
        return items;
    }

    private SqlNode parseSelectItem() {
        // *
        if (check(SqlTokenType.STAR)) {
            advance();
            SqlNode expr = new StarExpr();
            // 检查别名
            if (match(SqlTokenType.AS)) {
                String alias = (String) consume(SqlTokenType.IDENTIFIER, "Expected alias").getValue();
                return new AliasExpr(expr, alias);
            }
            return expr;
        }

        // table.*
        if (check(SqlTokenType.IDENTIFIER) && checkNext(SqlTokenType.DOT) && checkAt(2, SqlTokenType.STAR)) {
            String table = (String) advance().getValue();
            advance(); // .
            advance(); // *
            return new StarExpr(table);
        }

        SqlNode expr = parseExpression();

        // 别名
        if (match(SqlTokenType.AS)) {
            String alias = (String) consume(SqlTokenType.IDENTIFIER, "Expected alias").getValue();
            return new AliasExpr(expr, alias);
        } else if (check(SqlTokenType.IDENTIFIER) && !isKeyword(peek())) {
            String alias = (String) advance().getValue();
            return new AliasExpr(expr, alias);
        }

        return expr;
    }

    private TableRef parseTableRef() {
        TableRef left = parseTablePrimary();

        // 处理JOIN
        while (checkJoin()) {
            JoinRef.JoinType joinType = parseJoinType();
            consume(SqlTokenType.JOIN, "Expected JOIN");
            TableRef right = parseTablePrimary();

            SqlNode condition = null;
            if (joinType != JoinRef.JoinType.CROSS) {
                consume(SqlTokenType.ON, "Expected ON after JOIN");
                condition = parseExpression();
            }

            left = new JoinRef(left, joinType, right, condition);
        }

        return left;
    }

    private boolean checkJoin() {
        return check(SqlTokenType.JOIN) ||
               check(SqlTokenType.LEFT) ||
               check(SqlTokenType.RIGHT) ||
               check(SqlTokenType.INNER) ||
               check(SqlTokenType.FULL) ||
               check(SqlTokenType.CROSS);
    }

    private JoinRef.JoinType parseJoinType() {
        if (match(SqlTokenType.LEFT)) {
            match(SqlTokenType.OUTER);
            return JoinRef.JoinType.LEFT;
        }
        if (match(SqlTokenType.RIGHT)) {
            match(SqlTokenType.OUTER);
            return JoinRef.JoinType.RIGHT;
        }
        if (match(SqlTokenType.FULL)) {
            match(SqlTokenType.OUTER);
            return JoinRef.JoinType.FULL;
        }
        if (match(SqlTokenType.CROSS)) {
            return JoinRef.JoinType.CROSS;
        }
        match(SqlTokenType.INNER);
        return JoinRef.JoinType.INNER;
    }

    private TableRef parseTablePrimary() {
        // 子查询
        if (match(SqlTokenType.LPAREN)) {
            SelectStmt subquery = parseSelect();
            consume(SqlTokenType.RPAREN, "Expected ) after subquery");
            String alias = null;
            if (match(SqlTokenType.AS)) {
                alias = (String) consume(SqlTokenType.IDENTIFIER, "Expected alias").getValue();
            } else if (check(SqlTokenType.IDENTIFIER)) {
                alias = (String) advance().getValue();
            }
            return new SubqueryRef(subquery, alias);
        }

        // 表名
        String name = (String) consume(SqlTokenType.IDENTIFIER, "Expected table name").getValue();
        String alias = null;
        if (match(SqlTokenType.AS)) {
            alias = (String) consume(SqlTokenType.IDENTIFIER, "Expected alias").getValue();
        } else if (check(SqlTokenType.IDENTIFIER) && !isKeyword(peek())) {
            alias = (String) advance().getValue();
        }
        return new TableName(name, alias);
    }

    private List<SelectStmt.OrderItem> parseOrderBy() {
        List<SelectStmt.OrderItem> items = new ArrayList<>();
        do {
            SqlNode expr = parseExpression();
            boolean asc = true;
            if (match(SqlTokenType.ASC)) {
                asc = true;
            } else if (match(SqlTokenType.DESC)) {
                asc = false;
            }
            items.add(new SelectStmt.OrderItem(expr, asc));
        } while (match(SqlTokenType.COMMA));
        return items;
    }

    private List<SqlNode> parseExpressionList() {
        List<SqlNode> exprs = new ArrayList<>();
        do {
            exprs.add(parseExpression());
        } while (match(SqlTokenType.COMMA));
        return exprs;
    }

    // 表达式解析 (优先级从低到高)
    private SqlNode parseExpression() {
        return parseOr();
    }

    private SqlNode parseOr() {
        SqlNode left = parseAnd();
        while (match(SqlTokenType.OR)) {
            SqlNode right = parseAnd();
            left = new BinaryExpr(left, BinaryExpr.Op.OR, right);
        }
        return left;
    }

    private SqlNode parseAnd() {
        SqlNode left = parseNot();
        while (match(SqlTokenType.AND)) {
            SqlNode right = parseNot();
            left = new BinaryExpr(left, BinaryExpr.Op.AND, right);
        }
        return left;
    }

    private SqlNode parseNot() {
        if (match(SqlTokenType.NOT)) {
            SqlNode operand = parseNot();
            return new UnaryExpr(UnaryExpr.Op.NOT, operand);
        }
        return parseComparison();
    }

    private SqlNode parseComparison() {
        SqlNode left = parseTerm();

        // IS NULL / IS NOT NULL
        if (match(SqlTokenType.IS)) {
            boolean not = match(SqlTokenType.NOT);
            consume(SqlTokenType.NULL, "Expected NULL after IS");
            return new IsNullExpr(left, not);
        }

        // BETWEEN
        boolean not = false;
        if (check(SqlTokenType.NOT) && checkNext(SqlTokenType.BETWEEN)) {
            advance();
            not = true;
        }
        if (match(SqlTokenType.BETWEEN)) {
            SqlNode low = parseTerm();
            consume(SqlTokenType.AND, "Expected AND in BETWEEN");
            SqlNode high = parseTerm();
            return new BetweenExpr(left, low, high, not);
        }

        // IN
        if (check(SqlTokenType.NOT) && checkNext(SqlTokenType.IN)) {
            advance();
            not = true;
        }
        if (match(SqlTokenType.IN)) {
            consume(SqlTokenType.LPAREN, "Expected ( after IN");
            List<SqlNode> values = parseExpressionList();
            consume(SqlTokenType.RPAREN, "Expected ) after IN list");
            return new InListExpr(left, values, not);
        }

        // LIKE
        if (check(SqlTokenType.NOT) && checkNext(SqlTokenType.LIKE)) {
            advance();
            not = true;
        }
        if (match(SqlTokenType.LIKE)) {
            SqlNode pattern = parseTerm();
            return new LikeExpr(left, pattern, not);
        }

        // 比较操作符
        if (match(SqlTokenType.EQ)) {
            return new BinaryExpr(left, BinaryExpr.Op.EQ, parseTerm());
        }
        if (match(SqlTokenType.NE)) {
            return new BinaryExpr(left, BinaryExpr.Op.NE, parseTerm());
        }
        if (match(SqlTokenType.LT)) {
            return new BinaryExpr(left, BinaryExpr.Op.LT, parseTerm());
        }
        if (match(SqlTokenType.LE)) {
            return new BinaryExpr(left, BinaryExpr.Op.LE, parseTerm());
        }
        if (match(SqlTokenType.GT)) {
            return new BinaryExpr(left, BinaryExpr.Op.GT, parseTerm());
        }
        if (match(SqlTokenType.GE)) {
            return new BinaryExpr(left, BinaryExpr.Op.GE, parseTerm());
        }

        return left;
    }

    private SqlNode parseTerm() {
        SqlNode left = parseFactor();
        while (match(SqlTokenType.PLUS, SqlTokenType.MINUS, SqlTokenType.CONCAT)) {
            SqlTokenType op = previous().getType();
            BinaryExpr.Op bop = op == SqlTokenType.PLUS ? BinaryExpr.Op.PLUS :
                               op == SqlTokenType.MINUS ? BinaryExpr.Op.MINUS :
                               BinaryExpr.Op.CONCAT;
            SqlNode right = parseFactor();
            left = new BinaryExpr(left, bop, right);
        }
        return left;
    }

    private SqlNode parseFactor() {
        SqlNode left = parseUnary();
        while (match(SqlTokenType.STAR, SqlTokenType.DIVIDE, SqlTokenType.MODULO)) {
            SqlTokenType op = previous().getType();
            BinaryExpr.Op bop = op == SqlTokenType.STAR ? BinaryExpr.Op.MULTIPLY :
                               op == SqlTokenType.DIVIDE ? BinaryExpr.Op.DIVIDE :
                               BinaryExpr.Op.MODULO;
            SqlNode right = parseUnary();
            left = new BinaryExpr(left, bop, right);
        }
        return left;
    }

    private SqlNode parseUnary() {
        if (match(SqlTokenType.MINUS)) {
            return new UnaryExpr(UnaryExpr.Op.MINUS, parseUnary());
        }
        return parsePrimary();
    }

    private SqlNode parsePrimary() {
        // 字面量
        if (match(SqlTokenType.NUMBER)) {
            return new LiteralExpr(previous().getValue());
        }
        if (match(SqlTokenType.STRING)) {
            return new LiteralExpr(previous().getValue());
        }
        if (match(SqlTokenType.TRUE)) {
            return new LiteralExpr(true);
        }
        if (match(SqlTokenType.FALSE)) {
            return new LiteralExpr(false);
        }
        if (match(SqlTokenType.NULL)) {
            return new LiteralExpr(null);
        }

        // CASE表达式
        if (match(SqlTokenType.CASE)) {
            return parseCaseExpr();
        }

        // 聚合函数
        if (match(SqlTokenType.COUNT, SqlTokenType.SUM, SqlTokenType.AVG, SqlTokenType.MIN, SqlTokenType.MAX)) {
            String funcName = previous().getValue().toString().toUpperCase();
            consume(SqlTokenType.LPAREN, "Expected ( after " + funcName);

            boolean distinct = match(SqlTokenType.DISTINCT);
            List<SqlNode> args;

            if (check(SqlTokenType.STAR)) {
                advance();
                args = Collections.singletonList(new StarExpr());
            } else {
                args = parseExpressionList();
            }

            consume(SqlTokenType.RPAREN, "Expected ) after function arguments");
            return new FunctionExpr(funcName, args, distinct);
        }

        // 括号表达式或子查询
        if (match(SqlTokenType.LPAREN)) {
            if (check(SqlTokenType.SELECT)) {
                SelectStmt subquery = parseSelect();
                consume(SqlTokenType.RPAREN, "Expected ) after subquery");
                return new SubqueryExpr(subquery);
            }
            SqlNode expr = parseExpression();
            consume(SqlTokenType.RPAREN, "Expected )");
            return expr;
        }

        // 标识符 (列名或函数调用)
        if (match(SqlTokenType.IDENTIFIER)) {
            String name = (String) previous().getValue();

            // 函数调用
            if (match(SqlTokenType.LPAREN)) {
                List<SqlNode> args = new ArrayList<>();
                if (!check(SqlTokenType.RPAREN)) {
                    args = parseExpressionList();
                }
                consume(SqlTokenType.RPAREN, "Expected ) after function arguments");
                return new FunctionExpr(name, args);
            }

            // table.column
            if (match(SqlTokenType.DOT)) {
                if (match(SqlTokenType.STAR)) {
                    return new StarExpr(name);
                }
                String column = (String) consume(SqlTokenType.IDENTIFIER, "Expected column name").getValue();
                return new ColumnExpr(name, column);
            }

            return new ColumnExpr(name);
        }

        throw new RuntimeException("Unexpected token: " + peek());
    }

    private SqlNode parseCaseExpr() {
        List<CaseExpr.WhenClause> whenClauses = new ArrayList<>();
        while (match(SqlTokenType.WHEN)) {
            SqlNode condition = parseExpression();
            consume(SqlTokenType.THEN, "Expected THEN after WHEN condition");
            SqlNode result = parseExpression();
            whenClauses.add(new CaseExpr.WhenClause(condition, result));
        }

        SqlNode elseExpr = null;
        if (match(SqlTokenType.ELSE)) {
            elseExpr = parseExpression();
        }

        consume(SqlTokenType.END, "Expected END after CASE");
        return new CaseExpr(whenClauses, elseExpr);
    }

    // 辅助方法
    private boolean match(SqlTokenType... types) {
        for (SqlTokenType type : types) {
            if (check(type)) {
                advance();
                return true;
            }
        }
        return false;
    }

    private boolean check(SqlTokenType type) {
        if (isAtEnd()) return false;
        return peek().getType() == type;
    }

    private boolean checkNext(SqlTokenType type) {
        if (current + 1 >= tokens.size()) return false;
        return tokens.get(current + 1).getType() == type;
    }

    private boolean checkAt(int offset, SqlTokenType type) {
        if (current + offset >= tokens.size()) return false;
        return tokens.get(current + offset).getType() == type;
    }

    private SqlToken advance() {
        if (!isAtEnd()) current++;
        return previous();
    }

    private boolean isAtEnd() {
        return peek().getType() == SqlTokenType.EOF;
    }

    private SqlToken peek() {
        return tokens.get(current);
    }

    private SqlToken previous() {
        return tokens.get(current - 1);
    }

    private SqlToken consume(SqlTokenType type, String message) {
        if (check(type)) return advance();
        throw new RuntimeException(message + ", got: " + peek());
    }

    private boolean isKeyword(SqlToken token) {
        SqlTokenType type = token.getType();
        return type != SqlTokenType.IDENTIFIER &&
               type != SqlTokenType.NUMBER &&
               type != SqlTokenType.STRING;
    }
}

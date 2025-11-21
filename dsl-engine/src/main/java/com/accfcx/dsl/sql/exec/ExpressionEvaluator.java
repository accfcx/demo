package com.accfcx.dsl.sql.exec;

import com.accfcx.dsl.sql.parser.ast.*;
import com.accfcx.dsl.sql.schema.Row;
import com.accfcx.dsl.sql.schema.Schema;

import java.util.regex.Pattern;

/**
 * SQL表达式求值器
 * Expression evaluator for SQL expressions
 */
public class ExpressionEvaluator implements SqlVisitor<Object> {
    private final Schema schema;
    private Row currentRow;

    public ExpressionEvaluator(Schema schema) {
        this.schema = schema;
    }

    public Object evaluate(SqlNode expr, Row row) {
        this.currentRow = row;
        return expr.accept(this);
    }

    @Override
    public Object visitSelect(SelectStmt stmt) {
        throw new UnsupportedOperationException("Cannot evaluate SELECT statement as expression");
    }

    @Override
    public Object visitLiteral(LiteralExpr expr) {
        return expr.getValue();
    }

    @Override
    public Object visitColumn(ColumnExpr expr) {
        String colName = expr.getColumn();
        int index = schema.getColumnIndex(colName);
        if (index < 0) {
            // 尝试使用table.column格式
            if (expr.getTable() != null) {
                String fullName = expr.getTable() + "." + colName;
                index = schema.getColumnIndex(fullName);
            }
            if (index < 0) {
                throw new RuntimeException("Column not found: " + expr.getFullName());
            }
        }
        return currentRow.get(index);
    }

    @Override
    public Object visitBinary(BinaryExpr expr) {
        // 短路求值
        if (expr.getOperator() == BinaryExpr.Op.AND) {
            Object left = expr.getLeft().accept(this);
            if (!isTruthy(left)) return false;
            return isTruthy(expr.getRight().accept(this));
        }
        if (expr.getOperator() == BinaryExpr.Op.OR) {
            Object left = expr.getLeft().accept(this);
            if (isTruthy(left)) return true;
            return isTruthy(expr.getRight().accept(this));
        }

        Object left = expr.getLeft().accept(this);
        Object right = expr.getRight().accept(this);

        switch (expr.getOperator()) {
            case PLUS:
                return add(left, right);
            case MINUS:
                return subtract(left, right);
            case MULTIPLY:
                return multiply(left, right);
            case DIVIDE:
                return divide(left, right);
            case MODULO:
                return modulo(left, right);
            case CONCAT:
                return String.valueOf(left) + String.valueOf(right);
            case EQ:
                return equals(left, right);
            case NE:
                return !equals(left, right);
            case LT:
                return compare(left, right) < 0;
            case LE:
                return compare(left, right) <= 0;
            case GT:
                return compare(left, right) > 0;
            case GE:
                return compare(left, right) >= 0;
            default:
                throw new UnsupportedOperationException("Unknown operator: " + expr.getOperator());
        }
    }

    @Override
    public Object visitUnary(UnaryExpr expr) {
        Object operand = expr.getOperand().accept(this);
        switch (expr.getOperator()) {
            case NOT:
                return !isTruthy(operand);
            case MINUS:
                if (operand instanceof Number) {
                    if (operand instanceof Double) {
                        return -((Double) operand);
                    }
                    return -((Number) operand).longValue();
                }
                throw new RuntimeException("Cannot negate non-number: " + operand);
            default:
                throw new UnsupportedOperationException("Unknown unary operator: " + expr.getOperator());
        }
    }

    @Override
    public Object visitFunction(FunctionExpr expr) {
        String name = expr.getName().toUpperCase();
        var args = expr.getArguments();

        switch (name) {
            case "UPPER":
                return String.valueOf(args.get(0).accept(this)).toUpperCase();
            case "LOWER":
                return String.valueOf(args.get(0).accept(this)).toLowerCase();
            case "LENGTH":
            case "LEN":
                return String.valueOf(args.get(0).accept(this)).length();
            case "TRIM":
                return String.valueOf(args.get(0).accept(this)).trim();
            case "SUBSTR":
            case "SUBSTRING":
                String s = String.valueOf(args.get(0).accept(this));
                int start = toInt(args.get(1).accept(this));
                if (args.size() > 2) {
                    int len = toInt(args.get(2).accept(this));
                    return s.substring(start, Math.min(start + len, s.length()));
                }
                return s.substring(start);
            case "CONCAT":
                StringBuilder sb = new StringBuilder();
                for (SqlNode arg : args) {
                    sb.append(arg.accept(this));
                }
                return sb.toString();
            case "ABS":
                return Math.abs(toDouble(args.get(0).accept(this)));
            case "ROUND":
                return Math.round(toDouble(args.get(0).accept(this)));
            case "FLOOR":
                return Math.floor(toDouble(args.get(0).accept(this)));
            case "CEIL":
            case "CEILING":
                return Math.ceil(toDouble(args.get(0).accept(this)));
            case "SQRT":
                return Math.sqrt(toDouble(args.get(0).accept(this)));
            case "POWER":
            case "POW":
                return Math.pow(toDouble(args.get(0).accept(this)),
                               toDouble(args.get(1).accept(this)));
            case "COALESCE":
                for (SqlNode arg : args) {
                    Object val = arg.accept(this);
                    if (val != null) return val;
                }
                return null;
            case "NULLIF":
                Object val1 = args.get(0).accept(this);
                Object val2 = args.get(1).accept(this);
                return equals(val1, val2) ? null : val1;
            case "IF":
            case "IIF":
                boolean cond = isTruthy(args.get(0).accept(this));
                return cond ? args.get(1).accept(this) : args.get(2).accept(this);
            default:
                // 聚合函数在Aggregate节点中处理
                throw new UnsupportedOperationException("Unknown function: " + name);
        }
    }

    @Override
    public Object visitCase(CaseExpr expr) {
        for (CaseExpr.WhenClause when : expr.getWhenClauses()) {
            if (isTruthy(when.getCondition().accept(this))) {
                return when.getResult().accept(this);
            }
        }
        if (expr.getElseExpr() != null) {
            return expr.getElseExpr().accept(this);
        }
        return null;
    }

    @Override
    public Object visitInList(InListExpr expr) {
        Object value = expr.getExpression().accept(this);
        for (SqlNode item : expr.getValues()) {
            if (equals(value, item.accept(this))) {
                return !expr.isNot();
            }
        }
        return expr.isNot();
    }

    @Override
    public Object visitBetween(BetweenExpr expr) {
        Object value = expr.getExpression().accept(this);
        Object low = expr.getLow().accept(this);
        Object high = expr.getHigh().accept(this);
        boolean inRange = compare(value, low) >= 0 && compare(value, high) <= 0;
        return expr.isNot() ? !inRange : inRange;
    }

    @Override
    public Object visitLike(LikeExpr expr) {
        String value = String.valueOf(expr.getExpression().accept(this));
        String pattern = String.valueOf(expr.getPattern().accept(this));

        // 转换SQL LIKE模式为正则表达式
        String regex = pattern
            .replace(".", "\\.")
            .replace("*", "\\*")
            .replace("%", ".*")
            .replace("_", ".");

        boolean matches = Pattern.matches(regex, value);
        return expr.isNot() ? !matches : matches;
    }

    @Override
    public Object visitIsNull(IsNullExpr expr) {
        Object value = expr.getExpression().accept(this);
        boolean isNull = value == null;
        return expr.isNot() ? !isNull : isNull;
    }

    @Override
    public Object visitSubquery(SubqueryExpr expr) {
        throw new UnsupportedOperationException("Subquery evaluation not supported in expressions");
    }

    @Override
    public Object visitStar(StarExpr expr) {
        throw new UnsupportedOperationException("Star expression cannot be evaluated");
    }

    @Override
    public Object visitAlias(AliasExpr expr) {
        return expr.getExpression().accept(this);
    }

    // 辅助方法
    private boolean isTruthy(Object obj) {
        if (obj == null) return false;
        if (obj instanceof Boolean) return (Boolean) obj;
        if (obj instanceof Number) return ((Number) obj).doubleValue() != 0;
        if (obj instanceof String) return !((String) obj).isEmpty();
        return true;
    }

    private boolean equals(Object a, Object b) {
        if (a == null && b == null) return true;
        if (a == null || b == null) return false;
        if (a instanceof Number && b instanceof Number) {
            return ((Number) a).doubleValue() == ((Number) b).doubleValue();
        }
        return a.equals(b);
    }

    @SuppressWarnings("unchecked")
    private int compare(Object a, Object b) {
        if (a == null && b == null) return 0;
        if (a == null) return -1;
        if (b == null) return 1;

        if (a instanceof Number && b instanceof Number) {
            return Double.compare(((Number) a).doubleValue(), ((Number) b).doubleValue());
        }
        if (a instanceof Comparable && b instanceof Comparable) {
            return ((Comparable<Object>) a).compareTo(b);
        }
        return a.toString().compareTo(b.toString());
    }

    private Number add(Object a, Object b) {
        if (a == null || b == null) return null;
        double da = toDouble(a);
        double db = toDouble(b);
        if (a instanceof Double || b instanceof Double) {
            return da + db;
        }
        return toLong(a) + toLong(b);
    }

    private Number subtract(Object a, Object b) {
        if (a == null || b == null) return null;
        double da = toDouble(a);
        double db = toDouble(b);
        if (a instanceof Double || b instanceof Double) {
            return da - db;
        }
        return toLong(a) - toLong(b);
    }

    private Number multiply(Object a, Object b) {
        if (a == null || b == null) return null;
        double da = toDouble(a);
        double db = toDouble(b);
        if (a instanceof Double || b instanceof Double) {
            return da * db;
        }
        return toLong(a) * toLong(b);
    }

    private Number divide(Object a, Object b) {
        if (a == null || b == null) return null;
        return toDouble(a) / toDouble(b);
    }

    private Number modulo(Object a, Object b) {
        if (a == null || b == null) return null;
        if (a instanceof Double || b instanceof Double) {
            return toDouble(a) % toDouble(b);
        }
        return toLong(a) % toLong(b);
    }

    private double toDouble(Object obj) {
        if (obj instanceof Number) return ((Number) obj).doubleValue();
        return Double.parseDouble(obj.toString());
    }

    private long toLong(Object obj) {
        if (obj instanceof Number) return ((Number) obj).longValue();
        return Long.parseLong(obj.toString());
    }

    private int toInt(Object obj) {
        if (obj instanceof Number) return ((Number) obj).intValue();
        return Integer.parseInt(obj.toString());
    }
}

package com.accfcx.dsl.feature.eval;

import com.accfcx.dsl.feature.ast.*;
import com.accfcx.dsl.feature.function.BuiltinFunctions;
import com.accfcx.dsl.feature.function.FeatureFunction;
import com.accfcx.dsl.feature.lexer.TokenType;
import com.accfcx.dsl.feature.parser.Parser;

import java.util.*;

/**
 * DSL表达式求值器
 * Evaluator for executing DSL expressions
 * 支持嵌套特征调用
 */
public class Evaluator implements AstVisitor<Object> {
    private final EvalContext context;

    public Evaluator() {
        this.context = new EvalContext();
    }

    public Evaluator(EvalContext context) {
        this.context = context;
    }

    /**
     * 执行表达式字符串
     */
    public Object execute(String expression) {
        AstNode ast = Parser.parse(expression);
        return evaluate(ast);
    }

    /**
     * 执行AST
     */
    public Object evaluate(AstNode node) {
        return node.accept(this);
    }

    public EvalContext getContext() {
        return context;
    }

    @Override
    public Object visitLiteral(LiteralExpr expr) {
        return expr.getValue();
    }

    @Override
    public Object visitVariable(VariableExpr expr) {
        String name = expr.getName();

        // 首先检查是否是内置函数
        if (BuiltinFunctions.has(name)) {
            return BuiltinFunctions.get(name);
        }

        // 然后检查变量
        return context.getVariable(name);
    }

    @Override
    public Object visitBinary(BinaryExpr expr) {
        // 短路求值
        if (expr.getOperator() == TokenType.AND) {
            Object left = evaluate(expr.getLeft());
            if (!isTruthy(left)) return false;
            return isTruthy(evaluate(expr.getRight()));
        }

        if (expr.getOperator() == TokenType.OR) {
            Object left = evaluate(expr.getLeft());
            if (isTruthy(left)) return true;
            return isTruthy(evaluate(expr.getRight()));
        }

        Object left = evaluate(expr.getLeft());
        Object right = evaluate(expr.getRight());

        switch (expr.getOperator()) {
            // 算术运算
            case PLUS:
                if (left instanceof String || right instanceof String) {
                    return String.valueOf(left) + String.valueOf(right);
                }
                return add(asNumber(left), asNumber(right));
            case MINUS:
                return subtract(asNumber(left), asNumber(right));
            case MULTIPLY:
                return multiply(asNumber(left), asNumber(right));
            case DIVIDE:
                return divide(asNumber(left), asNumber(right));
            case MODULO:
                return modulo(asNumber(left), asNumber(right));
            case POWER:
                return Math.pow(asDouble(left), asDouble(right));

            // 比较运算
            case EQ:
                return Objects.equals(left, right);
            case NE:
                return !Objects.equals(left, right);
            case LT:
                return compare(left, right) < 0;
            case LE:
                return compare(left, right) <= 0;
            case GT:
                return compare(left, right) > 0;
            case GE:
                return compare(left, right) >= 0;

            // 位运算
            case BIT_AND:
                return asLong(left) & asLong(right);
            case BIT_OR:
                return asLong(left) | asLong(right);
            case BIT_XOR:
                return asLong(left) ^ asLong(right);
            case LEFT_SHIFT:
                return asLong(left) << asLong(right);
            case RIGHT_SHIFT:
                return asLong(left) >> asLong(right);

            default:
                throw new EvalException("Unknown binary operator: " + expr.getOperator());
        }
    }

    @Override
    public Object visitUnary(UnaryExpr expr) {
        Object operand = evaluate(expr.getOperand());

        switch (expr.getOperator()) {
            case MINUS:
                Number n = asNumber(operand);
                if (n instanceof Double) return -n.doubleValue();
                return -n.longValue();
            case NOT:
                return !isTruthy(operand);
            case BIT_NOT:
                return ~asLong(operand);
            default:
                throw new EvalException("Unknown unary operator: " + expr.getOperator());
        }
    }

    @Override
    public Object visitTernary(TernaryExpr expr) {
        Object condition = evaluate(expr.getCondition());
        if (isTruthy(condition)) {
            return evaluate(expr.getThenBranch());
        } else {
            return evaluate(expr.getElseBranch());
        }
    }

    @Override
    public Object visitCall(CallExpr expr) {
        Object callee = evaluate(expr.getCallee());

        // 求值参数
        List<Object> args = new ArrayList<>();
        for (AstNode arg : expr.getArguments()) {
            args.add(evaluate(arg));
        }

        // 内置函数
        if (callee instanceof FeatureFunction) {
            return ((FeatureFunction) callee).call(args, context);
        }

        // Lambda
        if (callee instanceof LambdaValue) {
            return ((LambdaValue) callee).call(args, context);
        }

        throw new EvalException("Not a callable: " + callee);
    }

    @Override
    public Object visitFeatureRef(FeatureRefExpr expr) {
        String featureName = expr.getFeatureName();

        // 检查循环依赖
        if (context.isEvaluatingFeature(featureName)) {
            throw new EvalException("Circular feature dependency detected: " + featureName);
        }

        // 获取特征定义
        EvalContext.FeatureDefinition feature = context.getFeature(featureName);
        if (feature == null) {
            throw new EvalException("Undefined feature: @" + featureName);
        }

        // 标记正在求值
        context.markEvaluatingFeature(featureName);

        try {
            // 解析并缓存AST
            AstNode ast = feature.getCachedAst();
            if (ast == null) {
                ast = Parser.parse(feature.getExpression());
                feature.setCachedAst(ast);
            }

            // 求值特征表达式
            return evaluate(ast);
        } finally {
            // 取消标记
            context.unmarkEvaluatingFeature(featureName);
        }
    }

    @Override
    public Object visitArrayAccess(ArrayAccessExpr expr) {
        Object array = evaluate(expr.getArray());
        Object index = evaluate(expr.getIndex());

        if (array instanceof List) {
            int idx = asInt(index);
            List<?> list = (List<?>) array;
            if (idx < 0 || idx >= list.size()) {
                throw new EvalException("Array index out of bounds: " + idx);
            }
            return list.get(idx);
        }

        if (array instanceof Map) {
            return ((Map<?, ?>) array).get(index);
        }

        if (array instanceof String) {
            int idx = asInt(index);
            String s = (String) array;
            if (idx < 0 || idx >= s.length()) {
                throw new EvalException("String index out of bounds: " + idx);
            }
            return String.valueOf(s.charAt(idx));
        }

        throw new EvalException("Cannot index: " + array);
    }

    @Override
    public Object visitPropertyAccess(PropertyAccessExpr expr) {
        Object object = evaluate(expr.getObject());
        String property = expr.getProperty();

        if (object instanceof Map) {
            return ((Map<?, ?>) object).get(property);
        }

        // 支持一些内置属性
        if (object instanceof List) {
            if ("length".equals(property) || "size".equals(property)) {
                return ((List<?>) object).size();
            }
        }

        if (object instanceof String) {
            if ("length".equals(property)) {
                return ((String) object).length();
            }
        }

        throw new EvalException("Cannot access property '" + property + "' on: " + object);
    }

    @Override
    public Object visitArray(ArrayExpr expr) {
        List<Object> result = new ArrayList<>();
        for (AstNode element : expr.getElements()) {
            result.add(evaluate(element));
        }
        return result;
    }

    @Override
    public Object visitMap(MapExpr expr) {
        Map<Object, Object> result = new LinkedHashMap<>();
        for (Map.Entry<AstNode, AstNode> entry : expr.getEntries().entrySet()) {
            Object key = evaluate(entry.getKey());
            Object value = evaluate(entry.getValue());
            result.put(key, value);
        }
        return result;
    }

    @Override
    public Object visitLambda(LambdaExpr expr) {
        return new LambdaValue(expr, context);
    }

    @Override
    public Object visitLet(LetExpr expr) {
        // 创建新作用域
        EvalContext localContext = context.createChild();
        Evaluator localEvaluator = new Evaluator(localContext);

        // 绑定变量
        for (Map.Entry<String, AstNode> binding : expr.getBindings().entrySet()) {
            Object value = localEvaluator.evaluate(binding.getValue());
            localContext.setVariable(binding.getKey(), value);
        }

        // 求值body
        return localEvaluator.evaluate(expr.getBody());
    }

    // 辅助方法
    private boolean isTruthy(Object obj) {
        if (obj == null) return false;
        if (obj instanceof Boolean) return (Boolean) obj;
        if (obj instanceof Number) return ((Number) obj).doubleValue() != 0;
        if (obj instanceof String) return !((String) obj).isEmpty();
        if (obj instanceof List) return !((List<?>) obj).isEmpty();
        if (obj instanceof Map) return !((Map<?, ?>) obj).isEmpty();
        return true;
    }

    private Number asNumber(Object obj) {
        if (obj instanceof Number) return (Number) obj;
        if (obj instanceof String) {
            String s = (String) obj;
            if (s.contains(".")) return Double.parseDouble(s);
            return Long.parseLong(s);
        }
        throw new EvalException("Cannot convert to number: " + obj);
    }

    private double asDouble(Object obj) {
        return asNumber(obj).doubleValue();
    }

    private long asLong(Object obj) {
        return asNumber(obj).longValue();
    }

    private int asInt(Object obj) {
        return asNumber(obj).intValue();
    }

    private Number add(Number a, Number b) {
        if (a instanceof Double || b instanceof Double) {
            return a.doubleValue() + b.doubleValue();
        }
        return a.longValue() + b.longValue();
    }

    private Number subtract(Number a, Number b) {
        if (a instanceof Double || b instanceof Double) {
            return a.doubleValue() - b.doubleValue();
        }
        return a.longValue() - b.longValue();
    }

    private Number multiply(Number a, Number b) {
        if (a instanceof Double || b instanceof Double) {
            return a.doubleValue() * b.doubleValue();
        }
        return a.longValue() * b.longValue();
    }

    private Number divide(Number a, Number b) {
        return a.doubleValue() / b.doubleValue();
    }

    private Number modulo(Number a, Number b) {
        if (a instanceof Double || b instanceof Double) {
            return a.doubleValue() % b.doubleValue();
        }
        return a.longValue() % b.longValue();
    }

    @SuppressWarnings("unchecked")
    private int compare(Object a, Object b) {
        if (a instanceof Number && b instanceof Number) {
            return Double.compare(((Number) a).doubleValue(), ((Number) b).doubleValue());
        }
        if (a instanceof Comparable && b instanceof Comparable) {
            return ((Comparable<Object>) a).compareTo(b);
        }
        throw new EvalException("Cannot compare: " + a + " and " + b);
    }
}

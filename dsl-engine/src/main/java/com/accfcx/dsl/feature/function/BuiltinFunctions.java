package com.accfcx.dsl.feature.function;

import com.accfcx.dsl.feature.eval.EvalContext;
import com.accfcx.dsl.feature.eval.LambdaValue;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 内置函数库
 * Built-in function library for feature processing
 */
public class BuiltinFunctions {
    private static final Map<String, FeatureFunction> FUNCTIONS = new HashMap<>();

    static {
        // 数学函数
        register("abs", (args, ctx) -> {
            Number n = asNumber(args.get(0));
            if (n instanceof Double) return Math.abs(n.doubleValue());
            return Math.abs(n.longValue());
        });

        register("ceil", (args, ctx) -> Math.ceil(asDouble(args.get(0))));
        register("floor", (args, ctx) -> Math.floor(asDouble(args.get(0))));
        register("round", (args, ctx) -> Math.round(asDouble(args.get(0))));
        register("sqrt", (args, ctx) -> Math.sqrt(asDouble(args.get(0))));
        register("pow", (args, ctx) -> Math.pow(asDouble(args.get(0)), asDouble(args.get(1))));
        register("log", (args, ctx) -> Math.log(asDouble(args.get(0))));
        register("log10", (args, ctx) -> Math.log10(asDouble(args.get(0))));
        register("exp", (args, ctx) -> Math.exp(asDouble(args.get(0))));
        register("sin", (args, ctx) -> Math.sin(asDouble(args.get(0))));
        register("cos", (args, ctx) -> Math.cos(asDouble(args.get(0))));
        register("tan", (args, ctx) -> Math.tan(asDouble(args.get(0))));

        register("min", (args, ctx) -> {
            if (args.isEmpty()) throw new RuntimeException("min requires at least one argument");
            if (args.get(0) instanceof List) {
                List<?> list = (List<?>) args.get(0);
                return list.stream().map(BuiltinFunctions::asDouble).min(Double::compare).orElse(0.0);
            }
            return args.stream().map(BuiltinFunctions::asDouble).min(Double::compare).orElse(0.0);
        });

        register("max", (args, ctx) -> {
            if (args.isEmpty()) throw new RuntimeException("max requires at least one argument");
            if (args.get(0) instanceof List) {
                List<?> list = (List<?>) args.get(0);
                return list.stream().map(BuiltinFunctions::asDouble).max(Double::compare).orElse(0.0);
            }
            return args.stream().map(BuiltinFunctions::asDouble).max(Double::compare).orElse(0.0);
        });

        register("sum", (args, ctx) -> {
            if (args.isEmpty()) return 0.0;
            if (args.get(0) instanceof List) {
                List<?> list = (List<?>) args.get(0);
                return list.stream().mapToDouble(BuiltinFunctions::asDouble).sum();
            }
            return args.stream().mapToDouble(BuiltinFunctions::asDouble).sum();
        });

        register("avg", (args, ctx) -> {
            if (args.isEmpty()) return 0.0;
            if (args.get(0) instanceof List) {
                List<?> list = (List<?>) args.get(0);
                return list.stream().mapToDouble(BuiltinFunctions::asDouble).average().orElse(0.0);
            }
            return args.stream().mapToDouble(BuiltinFunctions::asDouble).average().orElse(0.0);
        });

        // 字符串函数
        register("len", (args, ctx) -> {
            Object obj = args.get(0);
            if (obj instanceof String) return ((String) obj).length();
            if (obj instanceof List) return ((List<?>) obj).size();
            if (obj instanceof Map) return ((Map<?, ?>) obj).size();
            return 0;
        });

        register("str", (args, ctx) -> String.valueOf(args.get(0)));

        register("upper", (args, ctx) -> asString(args.get(0)).toUpperCase());
        register("lower", (args, ctx) -> asString(args.get(0)).toLowerCase());
        register("trim", (args, ctx) -> asString(args.get(0)).trim());

        register("substr", (args, ctx) -> {
            String s = asString(args.get(0));
            int start = asInt(args.get(1));
            if (args.size() > 2) {
                int end = asInt(args.get(2));
                return s.substring(start, Math.min(end, s.length()));
            }
            return s.substring(start);
        });

        register("split", (args, ctx) -> {
            String s = asString(args.get(0));
            String delim = asString(args.get(1));
            return Arrays.asList(s.split(delim));
        });

        register("join", (args, ctx) -> {
            List<?> list = asList(args.get(0));
            String delim = args.size() > 1 ? asString(args.get(1)) : ",";
            return list.stream().map(String::valueOf).collect(Collectors.joining(delim));
        });

        register("contains", (args, ctx) -> {
            Object container = args.get(0);
            Object element = args.get(1);
            if (container instanceof String) {
                return ((String) container).contains(String.valueOf(element));
            }
            if (container instanceof List) {
                return ((List<?>) container).contains(element);
            }
            if (container instanceof Map) {
                return ((Map<?, ?>) container).containsKey(element);
            }
            return false;
        });

        register("replace", (args, ctx) -> {
            String s = asString(args.get(0));
            String from = asString(args.get(1));
            String to = asString(args.get(2));
            return s.replace(from, to);
        });

        // 集合函数
        register("list", (args, ctx) -> new ArrayList<>(args));

        register("map", (args, ctx) -> {
            List<?> list = asList(args.get(0));
            LambdaValue lambda = asLambda(args.get(1));
            return list.stream()
                .map(item -> lambda.call(Collections.singletonList(item), ctx))
                .collect(Collectors.toList());
        });

        register("filter", (args, ctx) -> {
            List<?> list = asList(args.get(0));
            LambdaValue lambda = asLambda(args.get(1));
            return list.stream()
                .filter(item -> isTruthy(lambda.call(Collections.singletonList(item), ctx)))
                .collect(Collectors.toList());
        });

        register("reduce", (args, ctx) -> {
            List<?> list = asList(args.get(0));
            Object initial = args.get(1);
            LambdaValue lambda = asLambda(args.get(2));
            Object result = initial;
            for (Object item : list) {
                result = lambda.call(Arrays.asList(result, item), ctx);
            }
            return result;
        });

        register("sort", (args, ctx) -> {
            List<?> list = asList(args.get(0));
            List<Object> sorted = new ArrayList<>(list);
            sorted.sort((a, b) -> {
                if (a instanceof Comparable && b instanceof Comparable) {
                    return ((Comparable) a).compareTo(b);
                }
                return 0;
            });
            return sorted;
        });

        register("reverse", (args, ctx) -> {
            List<?> list = asList(args.get(0));
            List<Object> reversed = new ArrayList<>(list);
            Collections.reverse(reversed);
            return reversed;
        });

        register("head", (args, ctx) -> {
            List<?> list = asList(args.get(0));
            return list.isEmpty() ? null : list.get(0);
        });

        register("tail", (args, ctx) -> {
            List<?> list = asList(args.get(0));
            return list.isEmpty() ? Collections.emptyList() : list.subList(1, list.size());
        });

        register("take", (args, ctx) -> {
            List<?> list = asList(args.get(0));
            int n = asInt(args.get(1));
            return list.subList(0, Math.min(n, list.size()));
        });

        register("drop", (args, ctx) -> {
            List<?> list = asList(args.get(0));
            int n = asInt(args.get(1));
            return list.subList(Math.min(n, list.size()), list.size());
        });

        register("range", (args, ctx) -> {
            int start = asInt(args.get(0));
            int end = asInt(args.get(1));
            int step = args.size() > 2 ? asInt(args.get(2)) : 1;
            List<Integer> result = new ArrayList<>();
            for (int i = start; i < end; i += step) {
                result.add(i);
            }
            return result;
        });

        // 类型转换
        register("int", (args, ctx) -> asNumber(args.get(0)).longValue());
        register("float", (args, ctx) -> asNumber(args.get(0)).doubleValue());
        register("bool", (args, ctx) -> isTruthy(args.get(0)));

        // 条件函数
        register("if", (args, ctx) -> {
            boolean cond = isTruthy(args.get(0));
            return cond ? args.get(1) : args.get(2);
        });

        register("coalesce", (args, ctx) -> {
            for (Object arg : args) {
                if (arg != null) return arg;
            }
            return null;
        });

        register("nvl", (args, ctx) -> {
            Object value = args.get(0);
            Object defaultValue = args.get(1);
            return value != null ? value : defaultValue;
        });

        // 日期时间函数 (简化版)
        register("now", (args, ctx) -> System.currentTimeMillis());

        // 特征工程常用函数
        register("bucketize", (args, ctx) -> {
            double value = asDouble(args.get(0));
            List<?> boundaries = asList(args.get(1));
            for (int i = 0; i < boundaries.size(); i++) {
                if (value < asDouble(boundaries.get(i))) {
                    return i;
                }
            }
            return boundaries.size();
        });

        register("normalize", (args, ctx) -> {
            double value = asDouble(args.get(0));
            double min = asDouble(args.get(1));
            double max = asDouble(args.get(2));
            if (max - min == 0) return 0.0;
            return (value - min) / (max - min);
        });

        register("standardize", (args, ctx) -> {
            double value = asDouble(args.get(0));
            double mean = asDouble(args.get(1));
            double std = asDouble(args.get(2));
            if (std == 0) return 0.0;
            return (value - mean) / std;
        });

        register("onehot", (args, ctx) -> {
            Object value = args.get(0);
            List<?> categories = asList(args.get(1));
            List<Integer> result = new ArrayList<>();
            for (Object cat : categories) {
                result.add(Objects.equals(value, cat) ? 1 : 0);
            }
            return result;
        });

        // 调试
        register("print", (args, ctx) -> {
            System.out.println(args.stream().map(String::valueOf).collect(Collectors.joining(" ")));
            return null;
        });

        register("type", (args, ctx) -> {
            Object obj = args.get(0);
            if (obj == null) return "null";
            if (obj instanceof Number) return "number";
            if (obj instanceof String) return "string";
            if (obj instanceof Boolean) return "boolean";
            if (obj instanceof List) return "list";
            if (obj instanceof Map) return "map";
            if (obj instanceof LambdaValue) return "lambda";
            return obj.getClass().getSimpleName();
        });
    }

    public static void register(String name, FeatureFunction function) {
        FUNCTIONS.put(name, function);
    }

    public static FeatureFunction get(String name) {
        return FUNCTIONS.get(name);
    }

    public static boolean has(String name) {
        return FUNCTIONS.containsKey(name);
    }

    // 类型转换辅助方法
    private static double asDouble(Object obj) {
        if (obj instanceof Number) return ((Number) obj).doubleValue();
        if (obj instanceof String) return Double.parseDouble((String) obj);
        throw new RuntimeException("Cannot convert to double: " + obj);
    }

    private static Number asNumber(Object obj) {
        if (obj instanceof Number) return (Number) obj;
        if (obj instanceof String) {
            String s = (String) obj;
            if (s.contains(".")) return Double.parseDouble(s);
            return Long.parseLong(s);
        }
        throw new RuntimeException("Cannot convert to number: " + obj);
    }

    private static int asInt(Object obj) {
        return asNumber(obj).intValue();
    }

    private static String asString(Object obj) {
        return String.valueOf(obj);
    }

    private static List<?> asList(Object obj) {
        if (obj instanceof List) return (List<?>) obj;
        throw new RuntimeException("Expected list but got: " + obj);
    }

    private static LambdaValue asLambda(Object obj) {
        if (obj instanceof LambdaValue) return (LambdaValue) obj;
        throw new RuntimeException("Expected lambda but got: " + obj);
    }

    private static boolean isTruthy(Object obj) {
        if (obj == null) return false;
        if (obj instanceof Boolean) return (Boolean) obj;
        if (obj instanceof Number) return ((Number) obj).doubleValue() != 0;
        if (obj instanceof String) return !((String) obj).isEmpty();
        if (obj instanceof List) return !((List<?>) obj).isEmpty();
        if (obj instanceof Map) return !((Map<?, ?>) obj).isEmpty();
        return true;
    }
}

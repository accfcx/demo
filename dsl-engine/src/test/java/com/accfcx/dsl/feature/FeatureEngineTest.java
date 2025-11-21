package com.accfcx.dsl.feature;

import org.junit.Test;
import static org.junit.Assert.*;

/**
 * DSL Feature Engine Tests
 */
public class FeatureEngineTest {

    @Test
    public void testBasicArithmetic() {
        FeatureEngine engine = new FeatureEngine();

        assertEquals(5L, engine.compute("2 + 3"));
        assertEquals(6L, engine.compute("2 * 3"));
        assertEquals(1L, engine.compute("10 - 9"));
        assertEquals(2.5, engine.compute("5 / 2"));
        assertEquals(1L, engine.compute("10 % 3"));
        assertEquals(8.0, engine.compute("2 ** 3"));
    }

    @Test
    public void testVariables() {
        FeatureEngine engine = new FeatureEngine();
        engine.setVariable("x", 10);
        engine.setVariable("y", 20);

        assertEquals(30L, engine.compute("x + y"));
        assertEquals(200L, engine.compute("x * y"));
    }

    @Test
    public void testComparison() {
        FeatureEngine engine = new FeatureEngine();

        assertEquals(true, engine.compute("5 > 3"));
        assertEquals(false, engine.compute("5 < 3"));
        assertEquals(true, engine.compute("5 == 5"));
        assertEquals(true, engine.compute("5 != 3"));
        assertEquals(true, engine.compute("5 >= 5"));
        assertEquals(true, engine.compute("5 <= 5"));
    }

    @Test
    public void testLogical() {
        FeatureEngine engine = new FeatureEngine();

        assertEquals(true, engine.compute("true && true"));
        assertEquals(false, engine.compute("true && false"));
        assertEquals(true, engine.compute("true || false"));
        assertEquals(false, engine.compute("false || false"));
        assertEquals(false, engine.compute("!true"));
        assertEquals(true, engine.compute("!false"));
    }

    @Test
    public void testTernary() {
        FeatureEngine engine = new FeatureEngine();
        engine.setVariable("x", 10);

        assertEquals("big", engine.compute("x > 5 ? 'big' : 'small'"));
        assertEquals("small", engine.compute("x < 5 ? 'big' : 'small'"));
    }

    @Test
    public void testFeatureReference() {
        FeatureEngine engine = new FeatureEngine();

        engine.setVariable("age", 35);
        engine.defineFeature("age_group", "bucketize(age, [18, 25, 35, 45, 60])");
        engine.defineFeature("age_score", "@age_group * 10");

        assertEquals(2, engine.computeFeature("age_group"));
        assertEquals(20, engine.computeFeature("age_score"));
    }

    @Test
    public void testNestedFeatureReference() {
        FeatureEngine engine = new FeatureEngine();

        engine.setVariable("base", 10);
        engine.defineFeature("level1", "base * 2");
        engine.defineFeature("level2", "@level1 + 5");
        engine.defineFeature("level3", "@level2 * @level1");

        assertEquals(20L, engine.computeFeature("level1"));
        assertEquals(25L, engine.computeFeature("level2"));
        assertEquals(500L, engine.computeFeature("level3"));
    }

    @Test
    public void testBuiltinFunctions() {
        FeatureEngine engine = new FeatureEngine();

        assertEquals(5.0, engine.compute("abs(-5)"));
        assertEquals(3.0, engine.compute("ceil(2.3)"));
        assertEquals(2.0, engine.compute("floor(2.7)"));
        assertEquals(2.0, engine.compute("sqrt(4)"));
        assertEquals(8.0, engine.compute("pow(2, 3)"));
    }

    @Test
    public void testStringFunctions() {
        FeatureEngine engine = new FeatureEngine();

        assertEquals("HELLO", engine.compute("upper('hello')"));
        assertEquals("world", engine.compute("lower('WORLD')"));
        assertEquals("hello", engine.compute("trim('  hello  ')"));
        assertEquals("llo", engine.compute("substr('hello', 2)"));
        assertEquals(5, engine.compute("len('hello')"));
    }

    @Test
    public void testCollectionFunctions() {
        FeatureEngine engine = new FeatureEngine();

        assertEquals(6.0, engine.compute("sum([1, 2, 3])"));
        assertEquals(2.0, engine.compute("avg([1, 2, 3])"));
        assertEquals(3.0, engine.compute("max([1, 2, 3])"));
        assertEquals(1.0, engine.compute("min([1, 2, 3])"));
    }

    @Test
    public void testLambda() {
        FeatureEngine engine = new FeatureEngine();

        // Map
        Object result = engine.compute("map([1, 2, 3], lambda(x) -> x * 2)");
        assertTrue(result instanceof java.util.List);
        java.util.List<?> list = (java.util.List<?>) result;
        assertEquals(3, list.size());

        // Filter
        result = engine.compute("filter([1, 2, 3, 4, 5], lambda(x) -> x > 2)");
        list = (java.util.List<?>) result;
        assertEquals(3, list.size());
    }

    @Test
    public void testLetExpression() {
        FeatureEngine engine = new FeatureEngine();

        assertEquals(15L, engine.compute("let x = 5, y = 10 in x + y"));
        assertEquals(50L, engine.compute("let a = 5, b = 10 in a * b"));
    }

    @Test
    public void testNormalize() {
        FeatureEngine engine = new FeatureEngine();

        assertEquals(0.5, engine.compute("normalize(50, 0, 100)"));
        assertEquals(0.0, engine.compute("normalize(0, 0, 100)"));
        assertEquals(1.0, engine.compute("normalize(100, 0, 100)"));
    }

    @Test
    public void testBucketize() {
        FeatureEngine engine = new FeatureEngine();

        assertEquals(0, engine.compute("bucketize(10, [18, 25, 35])"));
        assertEquals(1, engine.compute("bucketize(20, [18, 25, 35])"));
        assertEquals(2, engine.compute("bucketize(30, [18, 25, 35])"));
        assertEquals(3, engine.compute("bucketize(40, [18, 25, 35])"));
    }

    @Test
    public void testOnehot() {
        FeatureEngine engine = new FeatureEngine();

        Object result = engine.compute("onehot('B', ['A', 'B', 'C'])");
        assertTrue(result instanceof java.util.List);
        java.util.List<?> list = (java.util.List<?>) result;
        assertEquals(3, list.size());
        assertEquals(0, list.get(0));
        assertEquals(1, list.get(1));
        assertEquals(0, list.get(2));
    }

    @Test(expected = Exception.class)
    public void testCircularDependency() {
        FeatureEngine engine = new FeatureEngine();

        engine.defineFeature("a", "@b + 1");
        engine.defineFeature("b", "@a + 1");

        engine.computeFeature("a"); // Should throw exception
    }
}

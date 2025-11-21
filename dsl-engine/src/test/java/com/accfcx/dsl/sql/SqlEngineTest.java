package com.accfcx.dsl.sql;

import com.accfcx.dsl.sql.exec.DataFrame;
import com.accfcx.dsl.sql.exec.SqlExecutor;
import com.accfcx.dsl.sql.schema.Row;
import org.junit.Before;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.*;

/**
 * SQL Engine Tests
 */
public class SqlEngineTest {

    private SqlExecutor executor;

    @Before
    public void setUp() {
        executor = new SqlExecutor();

        // 员工表
        executor.registerTable("employees",
            new String[]{"id", "name", "dept_id", "salary"},
            new Object[][]{
                {1, "Alice", 1, 50000},
                {2, "Bob", 1, 60000},
                {3, "Charlie", 2, 55000},
                {4, "Diana", 2, 70000},
                {5, "Eve", 3, 45000},
            }
        );

        // 部门表
        executor.registerTable("departments",
            new String[]{"id", "name"},
            new Object[][]{
                {1, "Engineering"},
                {2, "Sales"},
                {3, "Marketing"},
            }
        );
    }

    @Test
    public void testSelectAll() {
        DataFrame df = executor.execute("SELECT * FROM employees");
        List<Row> rows = df.collect();

        assertEquals(5, rows.size());
        assertEquals(4, df.getSchema().getColumnCount());
    }

    @Test
    public void testSelectColumns() {
        DataFrame df = executor.execute("SELECT name, salary FROM employees");
        List<Row> rows = df.collect();

        assertEquals(5, rows.size());
        assertEquals(2, df.getSchema().getColumnCount());
        assertEquals("name", df.getSchema().getColumn(0).getName());
        assertEquals("salary", df.getSchema().getColumn(1).getName());
    }

    @Test
    public void testWhereClause() {
        DataFrame df = executor.execute("SELECT * FROM employees WHERE salary > 50000");
        List<Row> rows = df.collect();

        assertEquals(3, rows.size());
    }

    @Test
    public void testWhereWithAnd() {
        DataFrame df = executor.execute(
            "SELECT * FROM employees WHERE dept_id = 1 AND salary > 55000");
        List<Row> rows = df.collect();

        assertEquals(1, rows.size());
        assertEquals("Bob", rows.get(0).get(1));
    }

    @Test
    public void testOrderBy() {
        DataFrame df = executor.execute(
            "SELECT name, salary FROM employees ORDER BY salary DESC");
        List<Row> rows = df.collect();

        assertEquals(5, rows.size());
        assertEquals("Diana", rows.get(0).get(0));
        assertEquals("Eve", rows.get(4).get(0));
    }

    @Test
    public void testLimit() {
        DataFrame df = executor.execute("SELECT * FROM employees LIMIT 3");
        List<Row> rows = df.collect();

        assertEquals(3, rows.size());
    }

    @Test
    public void testLimitWithOffset() {
        DataFrame df = executor.execute("SELECT * FROM employees LIMIT 2 OFFSET 2");
        List<Row> rows = df.collect();

        assertEquals(2, rows.size());
    }

    @Test
    public void testCount() {
        DataFrame df = executor.execute("SELECT COUNT(*) FROM employees");
        List<Row> rows = df.collect();

        assertEquals(1, rows.size());
        assertEquals(5L, rows.get(0).get(0));
    }

    @Test
    public void testSum() {
        DataFrame df = executor.execute("SELECT SUM(salary) FROM employees");
        List<Row> rows = df.collect();

        assertEquals(1, rows.size());
        assertEquals(280000.0, (Double) rows.get(0).get(0), 0.01);
    }

    @Test
    public void testAvg() {
        DataFrame df = executor.execute("SELECT AVG(salary) FROM employees");
        List<Row> rows = df.collect();

        assertEquals(1, rows.size());
        assertEquals(56000.0, (Double) rows.get(0).get(0), 0.01);
    }

    @Test
    public void testGroupBy() {
        DataFrame df = executor.execute(
            "SELECT dept_id, COUNT(*), AVG(salary) FROM employees GROUP BY dept_id");
        List<Row> rows = df.collect();

        assertEquals(3, rows.size());
    }

    @Test
    public void testInnerJoin() {
        DataFrame df = executor.execute(
            "SELECT e.name, d.name AS dept " +
            "FROM employees e " +
            "JOIN departments d ON e.dept_id = d.id");
        List<Row> rows = df.collect();

        assertEquals(5, rows.size());
        assertEquals(2, df.getSchema().getColumnCount());
    }

    @Test
    public void testLeftJoin() {
        // Add a department with no employees
        executor.registerTable("departments2",
            new String[]{"id", "name"},
            new Object[][]{
                {1, "Engineering"},
                {2, "Sales"},
                {3, "Marketing"},
                {4, "HR"},
            }
        );

        DataFrame df = executor.execute(
            "SELECT d.name, e.name AS emp " +
            "FROM departments2 d " +
            "LEFT JOIN employees e ON d.id = e.dept_id");
        List<Row> rows = df.collect();

        // Should include HR with null employee
        assertTrue(rows.size() >= 5);
    }

    @Test
    public void testDistinct() {
        DataFrame df = executor.execute("SELECT DISTINCT dept_id FROM employees");
        List<Row> rows = df.collect();

        assertEquals(3, rows.size());
    }

    @Test
    public void testAlias() {
        DataFrame df = executor.execute(
            "SELECT name AS employee_name, salary AS annual_salary FROM employees LIMIT 1");

        assertEquals("employee_name", df.getSchema().getColumn(0).getName());
        assertEquals("annual_salary", df.getSchema().getColumn(1).getName());
    }

    @Test
    public void testExpressionInSelect() {
        DataFrame df = executor.execute(
            "SELECT name, salary * 12 AS annual FROM employees LIMIT 1");
        List<Row> rows = df.collect();

        assertEquals(1, rows.size());
        // First employee salary is 50000, annual = 600000
        assertEquals(600000L, rows.get(0).get(1));
    }

    @Test
    public void testBetween() {
        DataFrame df = executor.execute(
            "SELECT * FROM employees WHERE salary BETWEEN 50000 AND 60000");
        List<Row> rows = df.collect();

        assertEquals(3, rows.size());
    }

    @Test
    public void testIn() {
        DataFrame df = executor.execute(
            "SELECT * FROM employees WHERE dept_id IN (1, 2)");
        List<Row> rows = df.collect();

        assertEquals(4, rows.size());
    }

    @Test
    public void testIsNull() {
        // Register table with null values
        executor.registerTable("products",
            new String[]{"id", "name", "price"},
            new Object[][]{
                {1, "Product A", 100},
                {2, "Product B", null},
                {3, "Product C", 200},
            }
        );

        DataFrame df = executor.execute("SELECT * FROM products WHERE price IS NULL");
        List<Row> rows = df.collect();

        assertEquals(1, rows.size());
        assertEquals("Product B", rows.get(0).get(1));
    }

    @Test
    public void testCaseExpression() {
        DataFrame df = executor.execute(
            "SELECT name, " +
            "CASE WHEN salary >= 60000 THEN 'High' " +
            "     WHEN salary >= 50000 THEN 'Medium' " +
            "     ELSE 'Low' END AS level " +
            "FROM employees");
        List<Row> rows = df.collect();

        assertEquals(5, rows.size());
    }

    @Test
    public void testComplexQuery() {
        DataFrame df = executor.execute(
            "SELECT d.name AS department, " +
            "       COUNT(*) AS emp_count, " +
            "       AVG(e.salary) AS avg_salary " +
            "FROM employees e " +
            "JOIN departments d ON e.dept_id = d.id " +
            "GROUP BY d.name " +
            "ORDER BY avg_salary DESC");

        List<Row> rows = df.collect();
        assertEquals(3, rows.size());
    }
}

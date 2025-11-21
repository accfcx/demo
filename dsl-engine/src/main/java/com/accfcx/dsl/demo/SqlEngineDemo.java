package com.accfcx.dsl.demo;

import com.accfcx.dsl.sql.exec.DataFrame;
import com.accfcx.dsl.sql.exec.SqlExecutor;

/**
 * 简单Spark SQL执行引擎示例
 * Simple Spark SQL Engine Demo
 */
public class SqlEngineDemo {

    public static void main(String[] args) {
        System.out.println("=== Simple Spark SQL Engine Demo ===\n");

        // 创建执行器
        SqlExecutor executor = createExecutorWithSampleData();

        // 示例1: 基本SELECT
        basicSelect(executor);

        // 示例2: WHERE过滤
        filterDemo(executor);

        // 示例3: JOIN操作
        joinDemo(executor);

        // 示例4: GROUP BY聚合
        aggregationDemo(executor);

        // 示例5: 复杂查询
        complexQueryDemo(executor);

        // 示例6: 表达式计算
        expressionDemo(executor);
    }

    private static SqlExecutor createExecutorWithSampleData() {
        SqlExecutor executor = new SqlExecutor();

        // 员工表
        executor.registerTable("employees",
            new String[]{"id", "name", "department_id", "salary", "hire_date"},
            new Object[][]{
                {1, "Alice", 101, 75000, "2020-01-15"},
                {2, "Bob", 102, 65000, "2019-06-20"},
                {3, "Charlie", 101, 80000, "2018-03-10"},
                {4, "Diana", 103, 90000, "2017-09-01"},
                {5, "Eve", 102, 70000, "2021-02-28"},
                {6, "Frank", 101, 72000, "2020-08-15"},
                {7, "Grace", 103, 85000, "2019-11-30"},
                {8, "Henry", 102, 68000, "2022-01-10"},
            }
        );

        // 部门表
        executor.registerTable("departments",
            new String[]{"id", "name", "location"},
            new Object[][]{
                {101, "Engineering", "Building A"},
                {102, "Sales", "Building B"},
                {103, "Marketing", "Building C"},
                {104, "HR", "Building A"},
            }
        );

        // 订单表
        executor.registerTable("orders",
            new String[]{"order_id", "customer_id", "product", "amount", "order_date"},
            new Object[][]{
                {1001, 1, "Laptop", 1200, "2023-01-15"},
                {1002, 2, "Phone", 800, "2023-01-20"},
                {1003, 1, "Tablet", 500, "2023-02-10"},
                {1004, 3, "Laptop", 1200, "2023-02-15"},
                {1005, 2, "Headphones", 150, "2023-03-01"},
                {1006, 4, "Phone", 850, "2023-03-10"},
                {1007, 1, "Mouse", 50, "2023-03-15"},
                {1008, 3, "Keyboard", 100, "2023-04-01"},
            }
        );

        return executor;
    }

    private static void basicSelect(SqlExecutor executor) {
        System.out.println("--- 1. Basic SELECT ---\n");

        // 全部列
        System.out.println("SELECT * FROM employees LIMIT 3:");
        DataFrame df1 = executor.execute("SELECT * FROM employees LIMIT 3");
        df1.show();

        // 指定列
        System.out.println("\nSELECT name, salary FROM employees:");
        DataFrame df2 = executor.execute("SELECT name, salary FROM employees");
        df2.show();

        // 别名
        System.out.println("\nSELECT name AS employee_name, salary * 12 AS annual_salary FROM employees:");
        DataFrame df3 = executor.execute(
            "SELECT name AS employee_name, salary * 12 AS annual_salary FROM employees LIMIT 5");
        df3.show();

        System.out.println();
    }

    private static void filterDemo(SqlExecutor executor) {
        System.out.println("--- 2. WHERE Filter ---\n");

        // 简单过滤
        System.out.println("SELECT * FROM employees WHERE salary > 70000:");
        executor.execute("SELECT * FROM employees WHERE salary > 70000").show();

        // 多条件
        System.out.println("\nSELECT * FROM employees WHERE department_id = 101 AND salary >= 75000:");
        executor.execute("SELECT * FROM employees WHERE department_id = 101 AND salary >= 75000").show();

        // BETWEEN
        System.out.println("\nSELECT name, salary FROM employees WHERE salary BETWEEN 65000 AND 75000:");
        executor.execute("SELECT name, salary FROM employees WHERE salary BETWEEN 65000 AND 75000").show();

        // IN
        System.out.println("\nSELECT * FROM employees WHERE department_id IN (101, 103):");
        executor.execute("SELECT * FROM employees WHERE department_id IN (101, 103)").show();

        // LIKE
        System.out.println("\nSELECT * FROM orders WHERE product LIKE '%phone%':");
        executor.execute("SELECT * FROM orders WHERE product LIKE '%phone%'").show();

        System.out.println();
    }

    private static void joinDemo(SqlExecutor executor) {
        System.out.println("--- 3. JOIN Operations ---\n");

        // INNER JOIN
        System.out.println("INNER JOIN employees with departments:");
        String sql = "SELECT e.name, e.salary, d.name AS dept_name, d.location " +
                    "FROM employees e " +
                    "JOIN departments d ON e.department_id = d.id";
        executor.execute(sql).show();

        // LEFT JOIN
        System.out.println("\nLEFT JOIN departments with employees (show all depts):");
        sql = "SELECT d.name AS department, d.location, e.name AS employee " +
              "FROM departments d " +
              "LEFT JOIN employees e ON d.id = e.department_id";
        executor.execute(sql).show();

        System.out.println();
    }

    private static void aggregationDemo(SqlExecutor executor) {
        System.out.println("--- 4. GROUP BY & Aggregation ---\n");

        // COUNT
        System.out.println("SELECT COUNT(*) AS total_employees FROM employees:");
        executor.execute("SELECT COUNT(*) AS total_employees FROM employees").show();

        // GROUP BY with aggregates
        System.out.println("\nEmployee count and avg salary by department:");
        String sql = "SELECT department_id, COUNT(*) AS emp_count, AVG(salary) AS avg_salary " +
                    "FROM employees GROUP BY department_id";
        executor.execute(sql).show();

        // Multiple aggregates
        System.out.println("\nSalary statistics:");
        sql = "SELECT MIN(salary) AS min_sal, MAX(salary) AS max_sal, AVG(salary) AS avg_sal, SUM(salary) AS total_sal " +
              "FROM employees";
        executor.execute(sql).show();

        // Group by with order
        System.out.println("\nOrders by product (sorted by total amount):");
        sql = "SELECT product, COUNT(*) AS order_count, SUM(amount) AS total_amount " +
              "FROM orders GROUP BY product ORDER BY total_amount DESC";
        executor.execute(sql).show();

        System.out.println();
    }

    private static void complexQueryDemo(SqlExecutor executor) {
        System.out.println("--- 5. Complex Queries ---\n");

        // 子查询 + JOIN + GROUP BY + ORDER BY
        System.out.println("Department statistics with employee details:");
        String sql = "SELECT d.name AS department, " +
                    "COUNT(*) AS emp_count, " +
                    "AVG(e.salary) AS avg_salary, " +
                    "MAX(e.salary) AS max_salary " +
                    "FROM employees e " +
                    "JOIN departments d ON e.department_id = d.id " +
                    "GROUP BY d.name " +
                    "ORDER BY avg_salary DESC";

        DataFrame df = executor.execute(sql);
        System.out.println("Execution Plan:");
        System.out.println(df.explain());
        System.out.println("\nResult:");
        df.show();

        // Customer order analysis
        System.out.println("\nCustomer order analysis:");
        sql = "SELECT customer_id, " +
              "COUNT(*) AS order_count, " +
              "SUM(amount) AS total_spent, " +
              "AVG(amount) AS avg_order " +
              "FROM orders " +
              "GROUP BY customer_id " +
              "ORDER BY total_spent DESC";
        executor.execute(sql).show();

        System.out.println();
    }

    private static void expressionDemo(SqlExecutor executor) {
        System.out.println("--- 6. Expression Calculations ---\n");

        // CASE表达式
        System.out.println("Salary level classification using CASE:");
        String sql = "SELECT name, salary, " +
                    "CASE " +
                    "  WHEN salary >= 85000 THEN 'Senior' " +
                    "  WHEN salary >= 70000 THEN 'Mid-level' " +
                    "  ELSE 'Junior' " +
                    "END AS level " +
                    "FROM employees " +
                    "ORDER BY salary DESC";
        executor.execute(sql).show();

        // 数学表达式
        System.out.println("\nCalculated columns:");
        sql = "SELECT name, salary, " +
              "salary * 12 AS annual_salary, " +
              "salary * 0.1 AS bonus, " +
              "salary * 12 + salary * 0.1 AS total_compensation " +
              "FROM employees " +
              "ORDER BY total_compensation DESC " +
              "LIMIT 5";
        executor.execute(sql).show();

        // 字符串函数
        System.out.println("\nString functions:");
        sql = "SELECT UPPER(name) AS upper_name, " +
              "LOWER(name) AS lower_name, " +
              "LENGTH(name) AS name_length " +
              "FROM employees LIMIT 3";
        executor.execute(sql).show();

        System.out.println();
    }
}

package com.accfcx.dsl.sql.rel;

import com.accfcx.dsl.sql.exec.ExpressionEvaluator;
import com.accfcx.dsl.sql.parser.ast.SqlNode;
import com.accfcx.dsl.sql.schema.Row;
import com.accfcx.dsl.sql.schema.Schema;

import java.util.ArrayList;
import java.util.List;

/**
 * JOIN操作
 * Join operator - combines rows from two relations
 */
public class Join extends RelNode {
    public enum JoinType {
        INNER, LEFT, RIGHT, FULL, CROSS
    }

    private final RelNode left;
    private final RelNode right;
    private final JoinType joinType;
    private final SqlNode condition;
    private final Schema outputSchema;
    private final ExpressionEvaluator evaluator;

    public Join(RelNode left, RelNode right, JoinType joinType, SqlNode condition) {
        this.left = left;
        this.right = right;
        this.joinType = joinType;
        this.condition = condition;
        this.outputSchema = left.getSchema().merge(right.getSchema());
        this.evaluator = new ExpressionEvaluator(outputSchema);
    }

    @Override
    public Schema getSchema() {
        return outputSchema;
    }

    @Override
    public RelIterator iterator() {
        return new JoinIterator();
    }

    @Override
    public String explain() {
        return joinType + " Join(" + condition + ")\n  " +
               left.explain().replace("\n", "\n  ") + "\n  " +
               right.explain().replace("\n", "\n  ");
    }

    private class JoinIterator implements RelIterator {
        private RelIterator leftIter;
        private List<Row> rightRows;
        private Row currentLeft;
        private int rightIndex;
        private boolean leftMatched;
        private List<Row> unmatchedRight;
        private int unmatchedRightIndex;
        private boolean processingUnmatched;

        public JoinIterator() {
            reset();
        }

        @Override
        public boolean hasNext() {
            // Cross join
            if (joinType == JoinType.CROSS) {
                return hasCrossNext();
            }

            // 其他类型的join
            return hasJoinNext();
        }

        private boolean hasCrossNext() {
            if (rightIndex < rightRows.size()) {
                return true;
            }
            while (leftIter.hasNext()) {
                currentLeft = leftIter.next();
                rightIndex = 0;
                if (!rightRows.isEmpty()) {
                    return true;
                }
            }
            return false;
        }

        private boolean hasJoinNext() {
            // 先处理当前左行与右行的匹配
            while (rightIndex < rightRows.size()) {
                Row rightRow = rightRows.get(rightIndex);
                Row merged = currentLeft.merge(rightRow);

                if (condition == null || evaluateCondition(merged)) {
                    return true;
                }
                rightIndex++;
            }

            // 左外连接: 如果左行没有匹配,输出左行+null
            if ((joinType == JoinType.LEFT || joinType == JoinType.FULL) &&
                currentLeft != null && !leftMatched) {
                leftMatched = true;
                return true;
            }

            // 获取下一个左行
            while (leftIter.hasNext()) {
                currentLeft = leftIter.next();
                rightIndex = 0;
                leftMatched = false;

                while (rightIndex < rightRows.size()) {
                    Row rightRow = rightRows.get(rightIndex);
                    Row merged = currentLeft.merge(rightRow);

                    if (condition == null || evaluateCondition(merged)) {
                        return true;
                    }
                    rightIndex++;
                }

                // 左外连接: 没有匹配
                if ((joinType == JoinType.LEFT || joinType == JoinType.FULL) && !leftMatched) {
                    leftMatched = true;
                    return true;
                }
            }

            // 全外连接: 处理未匹配的右行
            if (joinType == JoinType.FULL && !processingUnmatched) {
                processingUnmatched = true;
                unmatchedRightIndex = 0;
            }
            if (processingUnmatched && unmatchedRightIndex < unmatchedRight.size()) {
                return true;
            }

            return false;
        }

        @Override
        public Row next() {
            if (joinType == JoinType.CROSS) {
                Row result = currentLeft.merge(rightRows.get(rightIndex));
                rightIndex++;
                return result.withSchema(outputSchema);
            }

            // 全外连接: 未匹配的右行
            if (processingUnmatched) {
                Row rightRow = unmatchedRight.get(unmatchedRightIndex++);
                Object[] nullLeft = new Object[left.getSchema().getColumnCount()];
                return new Row(nullLeft).merge(rightRow).withSchema(outputSchema);
            }

            // 正常的匹配行
            if (rightIndex < rightRows.size()) {
                Row rightRow = rightRows.get(rightIndex);
                Row merged = currentLeft.merge(rightRow);

                if (condition == null || evaluateCondition(merged)) {
                    rightIndex++;
                    leftMatched = true;
                    // 从未匹配列表中移除
                    if (joinType == JoinType.FULL) {
                        unmatchedRight.remove(rightRow);
                    }
                    return merged.withSchema(outputSchema);
                }
                rightIndex++;
            }

            // 左外连接: 左行无匹配
            if ((joinType == JoinType.LEFT || joinType == JoinType.FULL) && !leftMatched) {
                leftMatched = true;
                Object[] nullRight = new Object[right.getSchema().getColumnCount()];
                return currentLeft.merge(new Row(nullRight)).withSchema(outputSchema);
            }

            throw new IllegalStateException("No more rows");
        }

        @Override
        public void reset() {
            leftIter = left.iterator();
            rightRows = collectRows(right.iterator());
            currentLeft = leftIter.hasNext() ? leftIter.next() : null;
            rightIndex = 0;
            leftMatched = false;
            unmatchedRight = new ArrayList<>(rightRows);
            unmatchedRightIndex = 0;
            processingUnmatched = false;
        }

        private boolean evaluateCondition(Row row) {
            Object result = evaluator.evaluate(condition, row);
            return result instanceof Boolean && (Boolean) result;
        }

        private List<Row> collectRows(RelIterator iter) {
            List<Row> rows = new ArrayList<>();
            while (iter.hasNext()) {
                rows.add(iter.next());
            }
            return rows;
        }
    }
}

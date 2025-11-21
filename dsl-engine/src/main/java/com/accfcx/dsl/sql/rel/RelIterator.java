package com.accfcx.dsl.sql.rel;

import com.accfcx.dsl.sql.schema.Row;

/**
 * 关系代数迭代器
 * Iterator for traversing relational data
 */
public interface RelIterator extends AutoCloseable {
    /**
     * 是否有下一行
     */
    boolean hasNext();

    /**
     * 获取下一行
     */
    Row next();

    /**
     * 重置迭代器
     */
    void reset();

    @Override
    default void close() {
        // 默认空实现
    }
}

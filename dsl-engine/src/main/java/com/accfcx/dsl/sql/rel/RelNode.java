package com.accfcx.dsl.sql.rel;

import com.accfcx.dsl.sql.schema.Schema;

/**
 * 关系代数节点基类
 * Base class for relational algebra operators
 */
public abstract class RelNode {
    protected Schema schema;

    public abstract Schema getSchema();

    /**
     * 获取行迭代器
     */
    public abstract RelIterator iterator();

    /**
     * 描述此节点
     */
    public abstract String explain();
}

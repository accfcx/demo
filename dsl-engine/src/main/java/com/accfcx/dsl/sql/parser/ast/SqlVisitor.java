package com.accfcx.dsl.sql.parser.ast;

/**
 * SQL AST访问者
 */
public interface SqlVisitor<T> {
    // 语句
    T visitSelect(SelectStmt stmt);

    // 表达式
    T visitLiteral(LiteralExpr expr);
    T visitColumn(ColumnExpr expr);
    T visitBinary(BinaryExpr expr);
    T visitUnary(UnaryExpr expr);
    T visitFunction(FunctionExpr expr);
    T visitCase(CaseExpr expr);
    T visitInList(InListExpr expr);
    T visitBetween(BetweenExpr expr);
    T visitLike(LikeExpr expr);
    T visitIsNull(IsNullExpr expr);
    T visitSubquery(SubqueryExpr expr);
    T visitStar(StarExpr expr);
    T visitAlias(AliasExpr expr);
}

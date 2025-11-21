package com.accfcx.dsl.feature.ast;

/**
 * AST访问者接口
 * Visitor pattern for traversing AST
 */
public interface AstVisitor<T> {
    // 表达式
    T visitLiteral(LiteralExpr expr);
    T visitVariable(VariableExpr expr);
    T visitBinary(BinaryExpr expr);
    T visitUnary(UnaryExpr expr);
    T visitTernary(TernaryExpr expr);
    T visitCall(CallExpr expr);
    T visitFeatureRef(FeatureRefExpr expr);
    T visitArrayAccess(ArrayAccessExpr expr);
    T visitPropertyAccess(PropertyAccessExpr expr);
    T visitArray(ArrayExpr expr);
    T visitMap(MapExpr expr);
    T visitLambda(LambdaExpr expr);
    T visitLet(LetExpr expr);
}

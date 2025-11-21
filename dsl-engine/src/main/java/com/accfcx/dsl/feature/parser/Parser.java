package com.accfcx.dsl.feature.parser;

import com.accfcx.dsl.feature.ast.*;
import com.accfcx.dsl.feature.lexer.Lexer;
import com.accfcx.dsl.feature.lexer.Token;
import com.accfcx.dsl.feature.lexer.TokenType;

import java.util.*;

/**
 * DSL语法解析器
 * Parser for building AST from tokens
 *
 * 支持的语法:
 * - 算术运算: +, -, *, /, %, **
 * - 比较运算: ==, !=, <, <=, >, >=
 * - 逻辑运算: &&, ||, !
 * - 三元运算: condition ? then : else
 * - 函数调用: func(arg1, arg2)
 * - 特征引用: @feature_name (支持嵌套调用其他特征)
 * - 数组字面量: [1, 2, 3]
 * - Map字面量: {key: value}
 * - Lambda表达式: lambda(x) -> x * 2
 * - Let绑定: let x = 1 in x + 1
 */
public class Parser {
    private final List<Token> tokens;
    private int current = 0;

    public Parser(List<Token> tokens) {
        this.tokens = tokens;
    }

    public static AstNode parse(String source) {
        Lexer lexer = new Lexer(source);
        List<Token> tokens = lexer.tokenize();
        Parser parser = new Parser(tokens);
        return parser.parse();
    }

    public AstNode parse() {
        AstNode expr = expression();
        if (!isAtEnd()) {
            throw new ParserException("Unexpected token", peek());
        }
        return expr;
    }

    // expression -> ternary
    private AstNode expression() {
        return ternary();
    }

    // ternary -> or ("?" expression ":" ternary)?
    private AstNode ternary() {
        AstNode expr = or();

        if (match(TokenType.QUESTION)) {
            AstNode thenBranch = expression();
            consume(TokenType.COLON, "Expected ':' after then branch");
            AstNode elseBranch = ternary();
            expr = new TernaryExpr(expr, thenBranch, elseBranch);
        }

        return expr;
    }

    // or -> and ("||" and)*
    private AstNode or() {
        AstNode expr = and();

        while (match(TokenType.OR)) {
            TokenType operator = previous().getType();
            AstNode right = and();
            expr = new BinaryExpr(expr, operator, right);
        }

        return expr;
    }

    // and -> bitOr ("&&" bitOr)*
    private AstNode and() {
        AstNode expr = bitOr();

        while (match(TokenType.AND)) {
            TokenType operator = previous().getType();
            AstNode right = bitOr();
            expr = new BinaryExpr(expr, operator, right);
        }

        return expr;
    }

    // bitOr -> bitXor ("|" bitXor)*
    private AstNode bitOr() {
        AstNode expr = bitXor();

        while (match(TokenType.BIT_OR)) {
            TokenType operator = previous().getType();
            AstNode right = bitXor();
            expr = new BinaryExpr(expr, operator, right);
        }

        return expr;
    }

    // bitXor -> bitAnd ("^" bitAnd)*
    private AstNode bitXor() {
        AstNode expr = bitAnd();

        while (match(TokenType.BIT_XOR)) {
            TokenType operator = previous().getType();
            AstNode right = bitAnd();
            expr = new BinaryExpr(expr, operator, right);
        }

        return expr;
    }

    // bitAnd -> equality ("&" equality)*
    private AstNode bitAnd() {
        AstNode expr = equality();

        while (match(TokenType.BIT_AND)) {
            TokenType operator = previous().getType();
            AstNode right = equality();
            expr = new BinaryExpr(expr, operator, right);
        }

        return expr;
    }

    // equality -> comparison (("==" | "!=") comparison)*
    private AstNode equality() {
        AstNode expr = comparison();

        while (match(TokenType.EQ, TokenType.NE)) {
            TokenType operator = previous().getType();
            AstNode right = comparison();
            expr = new BinaryExpr(expr, operator, right);
        }

        return expr;
    }

    // comparison -> shift (("<" | "<=" | ">" | ">=") shift)*
    private AstNode comparison() {
        AstNode expr = shift();

        while (match(TokenType.LT, TokenType.LE, TokenType.GT, TokenType.GE)) {
            TokenType operator = previous().getType();
            AstNode right = shift();
            expr = new BinaryExpr(expr, operator, right);
        }

        return expr;
    }

    // shift -> term (("<<" | ">>") term)*
    private AstNode shift() {
        AstNode expr = term();

        while (match(TokenType.LEFT_SHIFT, TokenType.RIGHT_SHIFT)) {
            TokenType operator = previous().getType();
            AstNode right = term();
            expr = new BinaryExpr(expr, operator, right);
        }

        return expr;
    }

    // term -> factor (("+" | "-") factor)*
    private AstNode term() {
        AstNode expr = factor();

        while (match(TokenType.PLUS, TokenType.MINUS)) {
            TokenType operator = previous().getType();
            AstNode right = factor();
            expr = new BinaryExpr(expr, operator, right);
        }

        return expr;
    }

    // factor -> power (("*" | "/" | "%") power)*
    private AstNode factor() {
        AstNode expr = power();

        while (match(TokenType.MULTIPLY, TokenType.DIVIDE, TokenType.MODULO)) {
            TokenType operator = previous().getType();
            AstNode right = power();
            expr = new BinaryExpr(expr, operator, right);
        }

        return expr;
    }

    // power -> unary ("**" power)?
    private AstNode power() {
        AstNode expr = unary();

        if (match(TokenType.POWER)) {
            TokenType operator = previous().getType();
            AstNode right = power(); // 右结合
            expr = new BinaryExpr(expr, operator, right);
        }

        return expr;
    }

    // unary -> ("!" | "-" | "~" | "not") unary | postfix
    private AstNode unary() {
        if (match(TokenType.NOT, TokenType.MINUS, TokenType.BIT_NOT)) {
            TokenType operator = previous().getType();
            AstNode right = unary();
            return new UnaryExpr(operator, right);
        }

        return postfix();
    }

    // postfix -> primary (call | arrayAccess | propertyAccess)*
    private AstNode postfix() {
        AstNode expr = primary();

        while (true) {
            if (match(TokenType.LPAREN)) {
                expr = finishCall(expr);
            } else if (match(TokenType.LBRACKET)) {
                AstNode index = expression();
                consume(TokenType.RBRACKET, "Expected ']' after index");
                expr = new ArrayAccessExpr(expr, index);
            } else if (match(TokenType.DOT)) {
                Token name = consume(TokenType.IDENTIFIER, "Expected property name after '.'");
                expr = new PropertyAccessExpr(expr, (String) name.getValue());
            } else {
                break;
            }
        }

        return expr;
    }

    private AstNode finishCall(AstNode callee) {
        List<AstNode> arguments = new ArrayList<>();

        if (!check(TokenType.RPAREN)) {
            do {
                arguments.add(expression());
            } while (match(TokenType.COMMA));
        }

        consume(TokenType.RPAREN, "Expected ')' after arguments");
        return new CallExpr(callee, arguments);
    }

    // primary -> NUMBER | STRING | BOOLEAN | NULL | IDENTIFIER | FEATURE_REF
    //          | "(" expression ")" | "[" array "]" | "{" map "}"
    //          | "lambda" lambda | "let" let
    private AstNode primary() {
        if (match(TokenType.NUMBER, TokenType.STRING, TokenType.BOOLEAN, TokenType.NULL)) {
            return new LiteralExpr(previous().getValue());
        }

        if (match(TokenType.IDENTIFIER)) {
            return new VariableExpr((String) previous().getValue());
        }

        if (match(TokenType.FEATURE_REF)) {
            return new FeatureRefExpr((String) previous().getValue());
        }

        if (match(TokenType.LPAREN)) {
            // 可能是分组表达式或lambda
            if (check(TokenType.RPAREN) || isLambdaParams()) {
                return parseLambdaFromParams();
            }
            AstNode expr = expression();
            consume(TokenType.RPAREN, "Expected ')' after expression");
            return expr;
        }

        if (match(TokenType.LBRACKET)) {
            return parseArray();
        }

        if (match(TokenType.LBRACE)) {
            return parseMap();
        }

        if (match(TokenType.LAMBDA)) {
            return parseLambda();
        }

        if (match(TokenType.LET)) {
            return parseLet();
        }

        throw new ParserException("Expected expression", peek());
    }

    private boolean isLambdaParams() {
        // 检查是否是 (x, y, ...) -> 形式
        int save = current;
        try {
            if (check(TokenType.IDENTIFIER)) {
                advance();
                while (match(TokenType.COMMA)) {
                    if (!match(TokenType.IDENTIFIER)) return false;
                }
                if (check(TokenType.RPAREN)) {
                    advance();
                    return check(TokenType.ARROW);
                }
            }
            return false;
        } finally {
            current = save;
        }
    }

    private AstNode parseLambdaFromParams() {
        List<String> params = new ArrayList<>();

        if (!check(TokenType.RPAREN)) {
            do {
                Token param = consume(TokenType.IDENTIFIER, "Expected parameter name");
                params.add((String) param.getValue());
            } while (match(TokenType.COMMA));
        }

        consume(TokenType.RPAREN, "Expected ')' after parameters");
        consume(TokenType.ARROW, "Expected '->' after parameters");
        AstNode body = expression();

        return new LambdaExpr(params, body);
    }

    private AstNode parseLambda() {
        consume(TokenType.LPAREN, "Expected '(' after 'lambda'");

        List<String> params = new ArrayList<>();
        if (!check(TokenType.RPAREN)) {
            do {
                Token param = consume(TokenType.IDENTIFIER, "Expected parameter name");
                params.add((String) param.getValue());
            } while (match(TokenType.COMMA));
        }

        consume(TokenType.RPAREN, "Expected ')' after parameters");
        consume(TokenType.ARROW, "Expected '->' after parameters");
        AstNode body = expression();

        return new LambdaExpr(params, body);
    }

    private AstNode parseLet() {
        Map<String, AstNode> bindings = new LinkedHashMap<>();

        do {
            Token name = consume(TokenType.IDENTIFIER, "Expected variable name");
            consume(TokenType.ASSIGN, "Expected '=' after variable name");
            AstNode value = expression();
            bindings.put((String) name.getValue(), value);
        } while (match(TokenType.COMMA));

        consume(TokenType.IN, "Expected 'in' after let bindings");
        AstNode body = expression();

        return new LetExpr(bindings, body);
    }

    private AstNode parseArray() {
        List<AstNode> elements = new ArrayList<>();

        if (!check(TokenType.RBRACKET)) {
            do {
                elements.add(expression());
            } while (match(TokenType.COMMA));
        }

        consume(TokenType.RBRACKET, "Expected ']' after array elements");
        return new ArrayExpr(elements);
    }

    private AstNode parseMap() {
        Map<AstNode, AstNode> entries = new LinkedHashMap<>();

        if (!check(TokenType.RBRACE)) {
            do {
                AstNode key;
                if (match(TokenType.IDENTIFIER)) {
                    // 支持 {name: value} 形式
                    key = new LiteralExpr(previous().getValue());
                } else {
                    key = expression();
                }
                consume(TokenType.COLON, "Expected ':' after map key");
                AstNode value = expression();
                entries.put(key, value);
            } while (match(TokenType.COMMA));
        }

        consume(TokenType.RBRACE, "Expected '}' after map entries");
        return new MapExpr(entries);
    }

    // 辅助方法
    private boolean match(TokenType... types) {
        for (TokenType type : types) {
            if (check(type)) {
                advance();
                return true;
            }
        }
        return false;
    }

    private boolean check(TokenType type) {
        if (isAtEnd()) return false;
        return peek().getType() == type;
    }

    private Token advance() {
        if (!isAtEnd()) current++;
        return previous();
    }

    private boolean isAtEnd() {
        return peek().getType() == TokenType.EOF;
    }

    private Token peek() {
        return tokens.get(current);
    }

    private Token previous() {
        return tokens.get(current - 1);
    }

    private Token consume(TokenType type, String message) {
        if (check(type)) return advance();
        throw new ParserException(message, peek());
    }
}

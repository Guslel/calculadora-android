package com.gustavo.calculadora;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;

/** Avaliador recursivo: + - × ÷ % (postfixo), parênteses, menos unário. */
public class Evaluator {
    private final String s;
    private int p = 0;
    private Evaluator(String s) { this.s = s; }

    public static BigDecimal eval(String expr) {
        Evaluator e = new Evaluator(expr);
        BigDecimal v = e.expr();
        if (e.p != e.s.length()) throw new ArithmeticException("Erro");
        return v;
    }

    private char peek() { return p < s.length() ? s.charAt(p) : '\0'; }

    private BigDecimal expr() {
        BigDecimal v = term();
        while (peek() == '+' || peek() == '−') {
            char op = s.charAt(p++);
            BigDecimal r = term();
            v = op == '+' ? v.add(r) : v.subtract(r);
        }
        return v;
    }

    private BigDecimal term() {
        BigDecimal v = unary();
        while (peek() == '×' || peek() == '÷') {
            char op = s.charAt(p++);
            BigDecimal r = unary();
            if (op == '×') v = v.multiply(r);
            else {
                if (r.signum() == 0) throw new ArithmeticException("Divisão por zero");
                v = v.divide(r, new MathContext(15, RoundingMode.HALF_EVEN));
            }
        }
        return v;
    }

    private BigDecimal unary() {
        if (peek() == '−') { p++; return unary().negate(); }
        if (peek() == '+') { p++; return unary(); }
        return postfix();
    }

    private BigDecimal postfix() {
        BigDecimal v = primary();
        while (peek() == '%') { p++; v = v.divide(BigDecimal.valueOf(100)); }
        return v;
    }

    private BigDecimal primary() {
        if (peek() == '(') {
            p++;
            BigDecimal v = expr();
            if (peek() == ')') p++;
            return v;
        }
        int st = p;
        while (Character.isDigit(peek()) || peek() == '.') p++;
        if (st == p) throw new ArithmeticException("Erro");
        return new BigDecimal(s.substring(st, p));
    }
}

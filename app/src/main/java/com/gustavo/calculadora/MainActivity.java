package com.gustavo.calculadora;

import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {
    private static final String OPS = "+−×÷";
    private StringBuilder sb = new StringBuilder();
    private boolean justEvaluated = false;
    private TextView exprView, resultView;

    private static final String[][] KEYS = {
        {"AC", "⌫", "%", "÷"},
        {"7", "8", "9", "×"},
        {"4", "5", "6", "−"},
        {"1", "2", "3", "+"},
        {"( )", "0", ",", "="},
    };

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_main);
        exprView = findViewById(R.id.expr);
        resultView = findViewById(R.id.result);
        if (b != null) { sb = new StringBuilder(b.getString("e", "")); }
        buildPad();
        refresh();
    }

    @Override protected void onSaveInstanceState(Bundle o) {
        super.onSaveInstanceState(o);
        o.putString("e", sb.toString());
    }

    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    private void buildPad() {
        LinearLayout pad = findViewById(R.id.pad);
        for (String[] row : KEYS) {
            LinearLayout r = new LinearLayout(this);
            r.setOrientation(LinearLayout.HORIZONTAL);
            for (String k : row) {
                TextView t = new TextView(this);
                t.setText(k);
                t.setGravity(Gravity.CENTER);
                t.setTextSize(k.equals("⌫") ? 26 : 28);
                boolean op = OPS.contains(k) && !k.equals("AC");
                boolean eq = k.equals("=");
                boolean fn = k.equals("AC") || k.equals("⌫") || k.equals("%") || k.equals("( )");
                int bg = eq ? 0xFFFF8A3D : op ? 0xFF2A2230 : fn ? 0xFF222733 : 0xFF181B22;
                int fg = eq ? 0xFF0F1115 : (op || k.equals("AC")) ? 0xFFFF8A3D : 0xFFF2F3F5;
                if (op) fg = 0xFFFF9F5E;
                t.setTextColor(fg);
                GradientDrawable g = new GradientDrawable();
                g.setCornerRadius(dp(28));
                g.setColor(bg);
                t.setBackground(g);
                t.setClickable(true);
                t.setOnClickListener(v -> { v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP); press(k); });
                t.setOnTouchListener((v, e) -> {
                    int a = e.getAction();
                    v.setAlpha(a == android.view.MotionEvent.ACTION_DOWN ? 0.7f : 1f);
                    return false;
                });
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(76), 1f);
                lp.setMargins(dp(5), dp(5), dp(5), dp(5));
                r.addView(t, lp);
            }
            pad.addView(r, new LinearLayout.LayoutParams(-1, -2));
        }
    }

    private char last() { return sb.length() == 0 ? '\0' : sb.charAt(sb.length() - 1); }

    private void press(String k) {
        if (justEvaluated) {
            // continuando após "=": operador usa o resultado, dígito começa do zero
            if (!(OPS.contains(k) || k.equals("%") || k.equals("⌫") || k.equals("AC"))) sb.setLength(0);
            justEvaluated = false;
        }
        switch (k) {
            case "AC": sb.setLength(0); break;
            case "⌫": if (sb.length() > 0) sb.setLength(sb.length() - 1); break;
            case "=": equals(); return;
            case "( )": paren(); break;
            case ",": comma(); break;
            case "%":
                if (Character.isDigit(last()) || last() == ')' || last() == '%') sb.append('%');
                break;
            default:
                if (OPS.contains(k)) op(k.charAt(0)); else sb.append(k);
        }
        refresh();
    }

    private void op(char o) {
        char l = last();
        if (sb.length() == 0) { if (o == '−') sb.append(o); return; }
        if (l == '(') { if (o == '−') sb.append(o); return; }
        if (OPS.indexOf(l) >= 0) {
            // troca o operador anterior (mantém negativo unário simples)
            sb.setCharAt(sb.length() - 1, o);
            if (sb.length() == 1 && o != '−') sb.setLength(0);
            return;
        }
        sb.append(o);
    }

    private void comma() {
        int i = sb.length() - 1;
        while (i >= 0 && (Character.isDigit(sb.charAt(i)) || sb.charAt(i) == '.')) {
            if (sb.charAt(i) == '.') return; // já tem vírgula neste número
            i--;
        }
        if (!Character.isDigit(last())) sb.append('0');
        sb.append('.');
    }

    private void paren() {
        int open = 0;
        for (int i = 0; i < sb.length(); i++) {
            if (sb.charAt(i) == '(') open++; else if (sb.charAt(i) == ')') open--;
        }
        char l = last();
        boolean canClose = open > 0 && (Character.isDigit(l) || l == ')' || l == '%');
        if (canClose) sb.append(')');
        else {
            if (Character.isDigit(l) || l == ')' || l == '%') sb.append('×');
            sb.append('(');
        }
    }

    private String closed() {
        StringBuilder t = new StringBuilder(sb);
        // remove operadores pendentes e fecha parênteses abertos
        while (t.length() > 0 && (OPS.indexOf(t.charAt(t.length() - 1)) >= 0 || t.charAt(t.length() - 1) == '.'))
            t.setLength(t.length() - 1);
        int open = 0;
        for (int i = 0; i < t.length(); i++) {
            if (t.charAt(i) == '(') open++; else if (t.charAt(i) == ')') open--;
        }
        while (t.length() > 0 && t.charAt(t.length() - 1) == '(') { t.setLength(t.length() - 1); open--; }
        for (; open > 0; open--) t.append(')');
        return t.toString();
    }

    private String format(BigDecimal v) {
        v = v.stripTrailingZeros();
        if (v.signum() == 0) return "0";
        DecimalFormatSymbols sy = new DecimalFormatSymbols(new Locale("pt", "BR"));
        if (v.abs().compareTo(new BigDecimal("1E15")) >= 0 || v.abs().compareTo(new BigDecimal("1E-9")) < 0) {
            return new DecimalFormat("0.######E0", sy).format(v);
        }
        DecimalFormat df = new DecimalFormat("#,##0.##########", sy);
        return df.format(v);
    }

    private String pretty(String raw) {
        return raw.replace('.', ',');
    }

    private void refresh() {
        exprView.setText(pretty(sb.toString()));
        resultView.setTextColor(0xFF8B93A7);
        resultView.setText("");
        String c = closed();
        if (c.isEmpty()) return;
        boolean hasOp = false;
        for (int i = 1; i < c.length(); i++) {
            char ch = c.charAt(i);
            if (OPS.indexOf(ch) >= 0 || ch == '%' || ch == '(') { hasOp = true; break; }
        }
        if (!hasOp) return;
        try { resultView.setText("= " + format(Evaluator.eval(c))); } catch (Exception ignored) { }
    }

    private void equals() {
        String c = closed();
        if (c.isEmpty()) return;
        try {
            BigDecimal v = Evaluator.eval(c);
            String plain = v.stripTrailingZeros().toPlainString().replace('-', '−');
            if (plain.length() > 40) throw new ArithmeticException();
            exprView.setText(format(v));
            resultView.setText(pretty(c));
            sb = new StringBuilder(plain);
            justEvaluated = true;
        } catch (ArithmeticException ex) {
            resultView.setTextColor(0xFFFF6B6B);
            resultView.setText(ex.getMessage() == null ? "Erro" : ex.getMessage());
        } catch (Exception ex) {
            resultView.setTextColor(0xFFFF6B6B);
            resultView.setText("Erro");
        }
    }
}
